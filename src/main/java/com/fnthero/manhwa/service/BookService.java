package com.fnthero.manhwa.service;

import com.fnthero.manhwa.dto.BookDTO;
import com.fnthero.manhwa.dto.BookTagCountDTO;
import com.fnthero.manhwa.dto.CompressDTO;
import com.fnthero.manhwa.lib.FileHashCalculator;
import com.fnthero.manhwa.lib.NaturalFilenameComparator;
import com.fnthero.manhwa.lib.SecurityUtils;
import com.fnthero.manhwa.models.*;
import com.fnthero.manhwa.models.id.BookReadId;
import com.fnthero.manhwa.models.id.BookStatusId;
import com.fnthero.manhwa.repositories.*;
import jakarta.annotation.PostConstruct;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookService {

    private final BookRepositories bookRepositories;
    private final BookPageRepositories bookPageRepositories;
    private final BookReadRepositories bookReadRepositories;
    private final BookLibraryRepositories bookLibraryRepositories;
    private final BookTagRepositories bookTagRepositories;
    private final BookStatusRepositories bookStatusRepositories;
    private final BookGroupService bookGroupService;
    private final ZipService zipService;
    private final MemberService memberService;
    private final SimpMessagingTemplate messagingTemplate;
    private final AtomicBoolean md5GenerationInProgress = new AtomicBoolean(false);
    private final AtomicBoolean scanInProgress = new AtomicBoolean(false);
    private static final Set<String> SUPPORTED_ARCHIVE_EXTENSIONS = Set.of(".zip", ".rar", ".7z");
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    String workingDirectory = System.getProperty("user.dir");

    @PostConstruct
    public void initialize() {
        log.info("시작합니다.");
    }

    @Async("fileProcessingExecutor")
    // @Scheduled(fixedDelay = 600000) // 1분마다 실행
    public void starter() {
        scanLibraries(bookLibraryRepositories.findAll());
    }

    @Async("fileProcessingExecutor")
    public void starter(int libIdx) {
        Optional<BookLibrary> library = bookLibraryRepositories.findById(libIdx);
        if (library.isEmpty()) {
            messagingTemplate.convertAndSend("/topic/file-processing", "선택한 라이브러리를 찾을 수 없습니다.");
            return;
        }
        scanLibraries(List.of(library.get()));
    }

    private void scanLibraries(List<BookLibrary> bookLibraries) {
        if (!scanInProgress.compareAndSet(false, true)) {
            log.info("이미 파일 스캔이 진행 중이므로 중복 요청을 건너뜁니다.");
            messagingTemplate.convertAndSend("/topic/file-processing", "이미 파일 처리가 진행 중입니다.");
            return;
        }
        try {
            // messagingTemplate.convertAndSend("/topic/file-processing", "파일 처리 시작");

            for (BookLibrary bookLibrary : bookLibraries) {
                messagingTemplate.convertAndSend("/topic/file-processing", "라이브러리 처리 중: " + bookLibrary.getName());
                processFiles(bookLibrary);
            }
            List<Integer> libraryIds = bookLibraries.stream().map(BookLibrary::getIdx).toList();
            normalizeFilenames(bookRepositories.findByLibIdxIn(libraryIds));

            List<Book> bookList = bookRepositories.findByLibIdxInAndTagGen(libraryIds, 0);
            setFolderTag(bookList);
            setFilenameTag(bookList);

            messagingTemplate.convertAndSend("/topic/file-processing", "파일 처리 완료");
        } catch (Exception e) {
            messagingTemplate.convertAndSend("/topic/file-processing", "오류 발생: " + e.getMessage());
            log.error("파일 스캔 시작 오류", e);
        } finally {
            scanInProgress.set(false);
        }
    }

    // public Book BookEntity(File file) throws IOException {
    // Tika tika = new Tika();

    // Book book = new Book();
    // book.setFilename(file.getName());
    // book.setFilesize(file.length());
    // book.setLast_modify_date(file.lastModified());
    // book.setFileMime(tika.detect(file));
    // book.setFilepath(file.getAbsolutePath());
    // book.setBookcode(makeShortUUID());
    // ZipFile zipFile = new ZipFile(book.getFilepath());
    // List<BookPage> bookPageList = zipService.list(zipFile, book.getBookcode());
    // book.setTotalPage(bookPageList.size());
    // book.setBookPage(bookPageList);
    // return book;
    // }

    public void save(Book book) {
        book = bookRepositories.save(book);
    }

    @Transactional
    public boolean delete(Book book) {
        String thumbFolderPath = workingDirectory + "/temp/thumb/" + book.getBookcode();
        try {
            bookPageRepositories.deleteByBookcode(book.getBookcode());
            bookReadRepositories.deleteByBookReadId_BookCode(book.getBookcode());
            bookStatusRepositories.deleteByBookStatusId_BookCode(book.getBookcode());
            bookTagRepositories.deleteByBookCode(book.getBookcode());
            bookRepositories.delete(book);

            // DB 작업 완료 후 관련 임시 폴더 및 실제 파일 삭제
            List<Member> memberList = memberService.list();
            for (Member member : memberList) {
                String userFolderPath = workingDirectory + "/temp/" + member.getNvId() + "/" + book.getBookcode();
                File folder1 = new File(userFolderPath);
                deleteFolder(folder1);
            }
            File folder2 = new File(thumbFolderPath);
            deleteFolder(folder2);

            // 실제 파일 삭제
            if (book.getFilepath() != null && !book.getFilepath().isEmpty()) {
                File actualFile = new File(book.getFilepath());
                if (actualFile.exists()) {
                    if (actualFile.isDirectory()) {
                        deleteFolder(actualFile);
                    } else {
                        actualFile.delete();
                    }
                }
            }
            log.info("도서 및 관련 데이터 삭제 완료: {}", book.getBookcode());
            return true;
        } catch (Exception e) {
            log.error("도서 삭제 오류: {}", book.getBookcode(), e);
            throw new RuntimeException("도서 삭제 실패: " + book.getBookcode(), e);
        }
    }

    // public boolean findFilePath(Book book) {
    // List<Book> bookList =
    // bookRepositories.findByFilepathAndFilesize(book.getFilepath(),
    // book.getFilesize());
    // return !bookList.isEmpty();
    // }

    public List<Book> saveAll(List<Book> bookList) {
        return bookRepositories.saveAll(bookList);
    }

    public List<Book> list() {
        return bookRepositories.getList();
    }

    public List<Book> listByTagGen() {
        return bookRepositories.findByTagGen(0);
    }

    public Page<BookDTO> list(Pageable pageable, int lib_idx, String path, String searchStr, List<String> tags,
            Long seed) {
        Page<BookDTO> bookList;
        // if (tags != null && !tags.isEmpty()) {
        // // 태그로 검색
        // bookList = bookRepositories.findByTags(lib_idx, path, searchStr, tags,
        // pageable);
        // } else {
        // 기존 검색 로직
        bookList = bookRepositories.getPage(pageable, lib_idx, path, searchStr, tags, seed);
        // }

        List<BookRead> bookReadList = bookReadRepositories.findByBookReadId_NvId(SecurityUtils.getCurrentNvId());
        List<String> bookCodes = bookList.getContent().stream()
                .map(BookDTO::getBookcode)
                .collect(Collectors.toList());

        List<BookTag> allBookTags = bookTagRepositories.findByBookCodeIn(bookCodes);
        Map<String, List<BookTag>> bookTagMap = allBookTags.stream()
                .collect(Collectors.groupingBy(BookTag::getBookCode));

        List<Integer> groupIdxs = bookList.getContent().stream()
                .map(BookDTO::getGroupIdx)
                .filter(idx -> idx != 0)
                .distinct()
                .collect(Collectors.toList());

        Map<Integer, List<BookTag>> groupTagMap = new HashMap<>();
        if (!groupIdxs.isEmpty()) {
            List<BookTag> allGroupTags = bookTagRepositories.findByGroupIdxInAndVersion(groupIdxs, 1);
            groupTagMap = allGroupTags.stream()
                    .collect(Collectors.groupingBy(BookTag::getGroupIdx));
        }

        for (BookDTO book : bookList.getContent()) {
            Optional<BookRead> bookRead = bookReadList.stream()
                    .filter(br -> br.getBookReadId().getBookCode().equals(book.getBookcode()))
                    .findFirst();
            bookRead.ifPresent(book::setBookRead);

            List<BookTag> combinedTags = new ArrayList<>();
            // 그룹 태그 추가
            if (book.getGroupIdx() != 0) {
                combinedTags.addAll(groupTagMap.getOrDefault(book.getGroupIdx(), new ArrayList<>()));
            }
            // 아직 이전되지 않았거나 개별적으로 남은 태그 추가 (필요시)
            List<BookTag> individualTags = bookTagMap.getOrDefault(book.getBookcode(), new ArrayList<>())
                    .stream().filter(t -> t.getVersion() == 0).toList();
            combinedTags.addAll(individualTags);

            book.setTags(combinedTags);
        }
        return bookList;
    }

    @Transactional
    public BookDTO view(String bookcode, boolean isPage) throws IOException {
        BookDTO book = bookRepositories.findByBookcode(bookcode);
        if (book == null) {
            return null;
        }
        List<BookPage> bookPageList = bookPageRepositories.findByBookcode(book.getBookcode());
        if (isPage && bookPageList.isEmpty()) {
            bookPageList = setBookPage(book, isPage);
            bookRepositories.incrementViewCount(book.getIdx());
        }
        book.setBookPage(bookPageRepositories.findByBookcode(bookcode));

        List<BookTag> combinedTags = new ArrayList<>();
        if (book.getGroupIdx() != 0) {
            combinedTags.addAll(bookTagRepositories.findByGroupIdxAndVersion(book.getGroupIdx(), 1));
        }
        List<BookTag> individualTags = bookTagRepositories.findByBookCode(bookcode).stream()
                .filter(t -> t.getVersion() == 0).collect(Collectors.toList());
        combinedTags.addAll(individualTags);
        book.setTags(combinedTags);

        book.setBookRead(
                bookReadRepositories.findByBookReadId_BookCodeAndBookReadId_NvId(bookcode,
                        SecurityUtils.getCurrentNvId()));
        book.setBookStatus(getBookStatus(bookcode));
        // 태그 정보 추가
        return book;
    }

    @Transactional
    public boolean pageUpdate(BookRead bookRead) {
        try {
            BookReadId id = bookRead.getBookReadId();
            String bookCode = id.getBookCode();
            String nvId = id.getNvId();

            // Atomic UPSERT (MERGE) 사용으로 경쟁 상태 및 트랜잭션 롤백 문제 해결
            bookReadRepositories.upsertPage(
                    bookCode,
                    nvId,
                    bookRead.isFirstEven(),
                    bookRead.getPage(),
                    bookRead.getPageEffect(),
                    bookRead.getPageSize(),
                    bookRead.getReadDirection());

            fileDelete(bookCode, bookRead.getPage());
            return true;
        } catch (Exception e) {
            log.error("페이지 업데이트 중 예상치 못한 오류: {}", bookRead.getBookReadId(), e);
            return false;
        }
    }

    public boolean fileDelete(String bookCode, int page) {
        // 주변 페이지 캐시는 요청 경합을 피하기 위해 읽기 중에는 제거하지 않는다.
        return true;

    }

    public boolean fileDeleteAll(String bookCode) {
        boolean isDelete = true;
        String outputFolderPath = workingDirectory + "/temp/" + SecurityUtils.getCurrentNvId() + "/" + bookCode
                + "/pic";
        List<BookPage> bookPageList = bookPageRepositories.findByBookcode(bookCode);
        for (BookPage bookPage : bookPageList) {
            String fileName = bookPage.getFile_name();
            int extensionIndex = fileName.lastIndexOf('.');
            if (extensionIndex < 0) {
                continue;
            }
            String ext = fileName.substring(extensionIndex);
            File entryDelete = new File(outputFolderPath, "file_" + bookPage.getPage() + ext);
            if (entryDelete.exists() && !entryDelete.delete()) {
                isDelete = false;
            }
        }
        return isDelete;

    }

    public String makeShortUUID() {
        String bookCode;
        do {
            byte[] randomBytes = new byte[9]; // 72 bits, URL-safe 12 character identifier
            SECURE_RANDOM.nextBytes(randomBytes);
            bookCode = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        } while (bookRepositories.existsByBookcode(bookCode));
        return bookCode;
    }

    public void processFiles(String directoryPath, int libIdx) throws IOException {
        BookLibrary library = new BookLibrary();
        library.setIdx(libIdx);
        library.setPath(directoryPath);
        library.setType(BookLibrary.TYPE_FILE);
        processFiles(library);
    }

    public void processFiles(BookLibrary library) throws IOException {
        String directoryPath = library.getPath();
        int libIdx = library.getIdx();
        // 이전에 등록된 파일 목록을 불러옴
        List<BookDTO> registeredBooks = bookRepositories.findByLibIdx(libIdx);
        List<String> supportedExtensions = new ArrayList<>(SUPPORTED_ARCHIVE_EXTENSIONS);
        // /data 폴더를 처리
        File directory = new File(directoryPath);
        if (Files.isSymbolicLink(directory.toPath())) {
            directory = new File(directory.getCanonicalPath());
        }
        validateLibraryRoot(directory);
        // System.out.println(registeredBooks);
        if (library.isFolderType()) {
            processFolderLibraryDirectory(directory, directory, registeredBooks, supportedExtensions, libIdx);
        } else {
            processDirectory(directory, directory, registeredBooks, supportedExtensions, libIdx);
        }
        // 삭제된 파일을 확인하고 데이터베이스에서 삭제
        List<String> currentFileNames = getFiles(directory, supportedExtensions, !library.isFolderType());
        // List<String> registeredFileNames = registeredBooks.stream()
        // .map(BookDTO::getFilepath)
        // .collect(Collectors.toList());

        List<BookDTO> currentBooks = currentFileNames.stream()
                .map(filepath -> registeredBooks.stream()
                        .filter(book -> book.getFilepath().equals(filepath))
                        .findFirst()
                        .orElse(null))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        registeredBooks.removeAll(currentBooks);
        // registeredFileNames.removeAll(currentFileNames);

        // 스캔 결과만으로 DB나 원본 파일을 자동 삭제하지 않는다. NAS 마운트/권한/I/O의
        // 일시적 장애를 실제 파일 삭제로 오인하는 것을 막고, 누락 항목은 별도 정리 흐름에서 확인한다.
        if (!registeredBooks.isEmpty()) {
            log.warn("현재 스캔에서 확인되지 않은 항목 {}개를 보존합니다. library={}", registeredBooks.size(),
                    directory.getAbsolutePath());
            messagingTemplate.convertAndSend("/topic/file-processing",
                    "확인되지 않은 기존 항목 " + registeredBooks.size() + "개를 안전하게 보존했습니다.");
        }
        // processFile();
    }

    private void validateLibraryRoot(File directory) throws IOException {
        if (!directory.exists()) {
            throw new IOException("라이브러리 경로가 존재하지 않습니다: " + directory.getAbsolutePath());
        }
        if (!directory.isDirectory()) {
            throw new IOException("라이브러리 경로가 디렉터리가 아닙니다: " + directory.getAbsolutePath());
        }
        if (!directory.canRead() || directory.listFiles() == null) {
            throw new IOException("라이브러리 경로를 읽을 수 없습니다: " + directory.getAbsolutePath());
        }
    }

    private void processDirectory(File root, File directory, List<BookDTO> registeredBooks,
            List<String> supportedExtensions, int libIdx) throws IOException {
        messagingTemplate.convertAndSend("/topic/file-processing", "디렉토리 처리 중: " + directory.getAbsolutePath());
        File[] files = directory.listFiles();
        if (files == null) {
            throw new IOException("스캔 중 디렉터리를 읽을 수 없습니다: " + directory.getAbsolutePath());
        }
        for (File file : files) {
            try {
                if (file.isDirectory()) {
                    registerSingleFile(root, file, registeredBooks, supportedExtensions, libIdx, true);
                    processDirectory(root, file, registeredBooks, supportedExtensions, libIdx);
                } else {
                    registerSingleFile(root, file, registeredBooks, supportedExtensions, libIdx, true);
                }
            } catch (IOException e) {
                throw e;
            } catch (Exception e) {
                log.error("파일 처리 중 예외 발생: " + file.getAbsolutePath(), e);
            }
        }
    }

    /**
     * Komga의 folder scanner처럼 압축 파일이 있는 각 폴더를 하나의 시리즈로 본다.
     * 하위 폴더는 각각 독립된 시리즈로 재귀 처리한다.
     */
    private void processFolderLibraryDirectory(File root, File directory, List<BookDTO> registeredBooks,
            List<String> supportedExtensions, int libIdx) throws IOException {
        messagingTemplate.convertAndSend("/topic/file-processing", "폴더형 디렉터리 처리 중: " + directory.getAbsolutePath());
        File[] children = directory.listFiles();
        if (children == null) {
            throw new IOException("스캔 중 디렉터리를 읽을 수 없습니다: " + directory.getAbsolutePath());
        }

        List<File> archives = Arrays.stream(children)
                .filter(File::isFile)
                .filter(file -> isSupportedArchive(file.getName(), supportedExtensions))
                .sorted(Comparator.comparing(File::getName, NaturalFilenameComparator.INSTANCE))
                .toList();

        List<String> orderedBookCodes = new ArrayList<>();
        for (File archive : archives) {
            Book savedBook = registerSingleFile(root, archive, registeredBooks, supportedExtensions, libIdx, false);
            if (savedBook != null) {
                orderedBookCodes.add(savedBook.getBookcode());
                continue;
            }
            findRegisteredBookCode(root, archive, registeredBooks).ifPresent(orderedBookCodes::add);
        }

        if (!orderedBookCodes.isEmpty()) {
            bookGroupService.synchronizeFolderGroup(directory.getName(), orderedBookCodes);
        }

        List<File> subDirectories = Arrays.stream(children)
                .filter(File::isDirectory)
                .sorted(Comparator.comparing(File::getName, NaturalFilenameComparator.INSTANCE))
                .toList();
        for (File subDirectory : subDirectories) {
            processFolderLibraryDirectory(root, subDirectory, registeredBooks, supportedExtensions, libIdx);
        }
    }

    private Optional<String> findRegisteredBookCode(File root, File file, List<BookDTO> registeredBooks)
            throws IOException {
        String canonicalPath = file.getCanonicalPath();
        String currentFolder = getRelativeFolder(root, file);
        String normalizedName = Normalizer.normalize(file.getName(), Normalizer.Form.NFC);
        return registeredBooks.stream()
                .filter(book -> Objects.equals(book.getFilepath(), canonicalPath)
                        || (Objects.equals(book.getFileFolder(), currentFolder)
                                && Objects.equals(book.getFilename(), normalizedName)))
                .map(BookDTO::getBookcode)
                .findFirst();
    }

    private Book registerSingleFile(File root, File file, List<BookDTO> registeredBooks,
            List<String> supportedExtensions, int libIdx, boolean autoCreateGroup) throws IOException {
        String currentFolder = getRelativeFolder(root, file);
        String originalName = file.getName();
        String normalizedName = Normalizer.normalize(originalName, Normalizer.Form.NFC);
        Tika tika = new Tika();

        if (file.isDirectory()) {
            if (!isFileRegistered(file.getCanonicalPath(), registeredBooks)) {
                messagingTemplate.convertAndSend("/topic/file-processing", "폴더 등록: " + normalizedName);
                BookDTO book = new BookDTO();
                book.setLibIdx(libIdx);
                book.setFilename(normalizedName);
                book.setLast_modify_date(file.lastModified());
                book.setFilesize(0);
                book.setFileMime("folder");
                book.setFilepath(file.getCanonicalPath());
                book.setBookcode(makeShortUUID());
                book.setFileFolder(currentFolder);
                book.setFileType(1);
                Book savedBook = bookRepositories.save(book.toBook());
                book = savedBook.toDTO();
                // 폴더도 그룹화 처리
                bookGroupService.addBookToGroup(
                        bookGroupService.getOrCreateGroup(book.getFilename(),
                                "Auto generated group for folder").getGroupIdx(),
                        book.getBookcode());
                registeredBooks.add(book);
                return savedBook;
            }
        } else {
            if (isSupportedArchive(file.getName(), supportedExtensions)) {
                // MD5 해시 계산 (중복 체크용)
                FileHashCalculator hashCalc = new FileHashCalculator(file.getCanonicalPath());
                String md5 = hashCalc.getMD5();

                // MD5 기반 중복 체크
                if (md5 != null && !md5.isEmpty()) {
                    List<Book> existingByMd5 = bookRepositories.findByMD5(md5);
                    if (!existingByMd5.isEmpty()) {
                        log.info("중복 파일 발견 (MD5: {}): {} (기존: {})", md5, file.getName(),
                                existingByMd5.get(0).getFilename());
                        messagingTemplate.convertAndSend("/topic/file-processing", "중복 파일 제외: " + file.getName());
                        return null;
                    }
                }

                if (!isFileRegistered(file.getCanonicalPath(), registeredBooks)
                        && bookRepositories.findByLibIdxAndFileFolderAndFilename(libIdx, currentFolder, normalizedName)
                                .isEmpty()) {
                    messagingTemplate.convertAndSend("/topic/file-processing", "파일 등록: " + normalizedName);
                    BookDTO book = new BookDTO();
                    book.setLibIdx(libIdx);
                    book.setFilename(normalizedName);
                    book.setLast_modify_date(file.lastModified());
                    Path path = Paths.get(file.getCanonicalPath());
                    try {
                        BasicFileAttributes bfa = Files.readAttributes(path, BasicFileAttributes.class);
                        book.setFileCreateTime(fileTimeToSqlDate(bfa.creationTime()));
                    } catch (IOException e) {
                        messagingTemplate.convertAndSend("/topic/file-processing", "파일 에러: " + file.getName());
                    }

                    book.setFilesize(file.length());
                    book.setFileMime(tika.detect(file));
                    book.setFilepath(file.getCanonicalPath());
                    book.setBookcode(makeShortUUID());
                    book.setFileType(0);
                    book.setFileFolder(currentFolder);
                    book.setMD5(md5); // 이미 계산된 MD5 저장
                    Book savedBook = bookRepositories.save(book.toBook());
                    book = savedBook.toDTO();

                    if (autoCreateGroup) {
                        // 파일형은 기존 동작대로 파일마다 그룹을 생성한다.
                        bookGroupService.addBookToGroup(
                                bookGroupService.getOrCreateGroup(book.getFilename(),
                                        "Auto generated group for " + book.getFilename()).getGroupIdx(),
                                book.getBookcode());
                    }
                    registeredBooks.add(book);
                    return savedBook;
                }
            }
        }
        return null;
    }

    private String getRelativeFolder(File root, File file) throws IOException {
        Path rootPath = root.getCanonicalFile().toPath();
        Path filePath = file.getCanonicalFile().toPath();
        Path relativePath = rootPath.relativize(filePath);
        Path parent = relativePath.getParent();
        if (parent == null) {
            return "/";
        }
        return "/" + parent.toString().replace(File.separatorChar, '/') + "/";
    }

    private List<String> getFiles(File directory, List<String> supportedExtensions, boolean includeDirectories)
            throws IOException {
        File[] files = directory.listFiles();
        List<String> fileList = new ArrayList<>();
        if (files == null) {
            throw new IOException("파일 목록을 읽을 수 없습니다: " + directory.getAbsolutePath());
        }
        for (File file : files) {
            if (file.isDirectory()) {
                if (includeDirectories) {
                    fileList.add(file.getCanonicalPath());
                }
                fileList.addAll(getFiles(file, supportedExtensions, includeDirectories));
            } else {
                if (isSupportedArchive(file.getName(), supportedExtensions)) {
                    fileList.add(file.getCanonicalPath());
                }
            }
        }
        return fileList;
    }

    private boolean isSupportedArchive(String filename, List<String> supportedExtensions) {
        String lowerFilename = filename.toLowerCase(Locale.ROOT);
        return supportedExtensions.stream().anyMatch(lowerFilename::endsWith);
    }

    private boolean isFileRegistered(String filePath, List<BookDTO> registeredBooks) {
        return registeredBooks.stream()
                .anyMatch(book -> {
                    // System.out.println(book.getFilepath()+"==="+filePath+"="+book.getFilepath().equals(filePath));
                    // return book.getFilepath().equals(filePath);
                    return Objects.equals(book.getFilepath(), filePath);
                });
    }

    @Async("fileProcessingExecutor")
    @Transactional
    public CompletableFuture<Void> processFile() {
        List<Book> bookList = bookRepositories.getNullMD5();
        log.info("{} 개의 MD5 생성 대상 발견", bookList.size());
        for (Book book : bookList) {
            // System.out.println(book);
            // setBookPage(book, false);
        }
        // /data 폴더에서 모든 zip 파일 가져오기
        // File dataFolder = new File("/data");
        // File[] zipFiles = dataFolder.listFiles((dir, name) ->
        // name.toLowerCase().endsWith(".zip"));
        //
        // if (zipFiles != null) {
        // for (File zipFile : zipFiles) {
        // // 각 zip 파일에서 이미지 파일 추출 후 디비에 저장하는 작업 수행
        // // 예: ImageExtractor.extractAndSaveImages(zipFile);
        // // 예: 디비 저장 작업 수행
        // }
        // }

        return CompletableFuture.completedFuture(null);
    }

    @Transactional
    public List<BookPage> setBookPage(BookDTO book, boolean isPage) {
        String bookCode = book.getBookcode();
        // Use interned bookCode to synchronize on the specific book
        synchronized (bookCode.intern()) {
            List<BookPage> existingPages = bookPageRepositories.findByBookcode(bookCode);
            if (!existingPages.isEmpty() && !isPage) {
                return existingPages;
            }

            List<BookPage> bookPageList = new ArrayList<>();
            File bookFile = new File(book.getFilepath());
            if (bookFile.exists()) {
                FileHashCalculator fileHashCalculator = new FileHashCalculator(book.getFilepath());
                if (book.getTotalPage() == 0 || isPage) {
                    // 기존 페이지 정보 삭제 (중복 방지)
                    bookPageRepositories.deleteByBookcode(bookCode);

                    try (CompressDTO compressDTO = zipService.openCompressFile(book.getFilepath())) {
                        bookPageList = zipService.list(compressDTO, bookCode);
                        if (!bookPageList.isEmpty()) {
                            bookPageRepositories.saveAll(bookPageList);
                            book.setTotalPage(bookPageList.size());
                            book.setBookPage(bookPageList);
                        }
                    } catch (Exception e) {
                        log.error("Failed to extract book pages for: " + bookCode, e);
                    }
                }
                String md5 = fileHashCalculator.getMD5();
                book.setMD5(md5);
                final int resolvedTotalPage = book.getTotalPage();
                bookRepositories.findById(book.getIdx()).ifPresent(entity -> {
                    if (resolvedTotalPage > 0) {
                        entity.setTotalPage(resolvedTotalPage);
                    }
                    if (md5 != null && !md5.isEmpty()) {
                        entity.setMD5(md5);
                    }
                    bookRepositories.save(entity);
                });
            }
            return bookPageList;
        }
    }

    // @Scheduled(fixedDelay = 60000) // 1분마다 실행
    public void scheduleMD5Generation() throws IOException {
        // MD5 생성 작업이 이미 진행 중이면 스케줄러를 실행하지 않음
        if (md5GenerationInProgress.get()) {
            return;
        }
        // MD5 생성 작업 시작
        md5GenerationInProgress.set(true);
        List<BookLibrary> bookLibraries = bookLibraryRepositories.findAll();
        for (BookLibrary bookLibrary : bookLibraries) {
            processFiles(bookLibrary);
        }
        // MD5 생성 작업 완료 후 플래그 변경
        md5GenerationInProgress.set(false);
    }

    public boolean deleteFolder(File folder) {
        if (folder.exists()) {
            // 폴더 내의 모든 파일 및 하위 폴더 삭제
            File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        // 재귀적으로 폴더 삭제
                        deleteFolder(file);
                    } else {
                        // 파일 삭제
                        file.delete();
                    }
                }
            }
            // 폴더 삭제
            return folder.delete();
            // System.out.println("폴더 및 내부 파일 삭제가 완료되었습니다.");
        } else {
            return false;
            // System.out.println("폴더가 존재하지 않습니다.");
        }
    }

    @Transactional
    public boolean bookTagSave(BookTag bookTag) {
        try {

            bookTagRepositories.save(bookTag);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Transactional
    public boolean bookTagSaveAll(List<BookTag> bookTags) {
        try {

            bookTagRepositories.saveAll(bookTags);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Map<String, String>> bookTagValueList() {
        return bookTagRepositories.listGroupValue();
    }

    public List<BookTagCountDTO> bookTagValueCountList() {
        return bookTagRepositories.listByTagCount();
    }

    @Transactional
    public List<BookPage> bookPageSizeUpdate(List<BookPage> bookPageList) {
        return bookPageRepositories.saveAll(bookPageList);
    }

    @Transactional
    public boolean updateMainPage(String bookCode, int page) {
        Optional<Book> bookOpt = bookRepositories.findBookByBookcode(bookCode);
        if (bookOpt.isPresent()) {
            Book book = bookOpt.get();
            book.setMainPage(page);
            bookRepositories.save(book);
            return true;
        }
        return false;
    }

    @Transactional
    @Async("fileProcessingExecutor")
    public void addTag(String bookCode, String tagName, String tagValue) {
        try {
            BookDTO book = bookRepositories.findByBookcode(bookCode);
            if (book != null) {
                BookTag bookTag = new BookTag();
                bookTag.setBookCode(bookCode);
                bookTag.setTagName(tagName);
                bookTag.setTagValue(tagValue);
                bookTag.setSeq(0); // 기본값으로 0 설정
                bookTagRepositories.save(bookTag);
            }
        } catch (Exception e) {
            log.error("태그 추가 오류: {}", bookCode, e);
        }
    }

    public long fileTimeToMillis(FileTime fileTime) {
        return fileTime.to(TimeUnit.MILLISECONDS);
    }

    public java.sql.Date fileTimeToSqlDate(FileTime fileTime) {
        long millis = fileTimeToMillis(fileTime);
        return new java.sql.Date(millis);
    }

    public BookStatus getBookStatus(String bookCode) {
        BookStatusId id = new BookStatusId();
        id.setBookCode(bookCode);
        id.setNvId(SecurityUtils.getCurrentNvId());
        return bookStatusRepositories.findById(id).orElse(new BookStatus());
    }

    public BookStatus saveBookStatus(BookStatus bookStatus) {

        return bookStatusRepositories.save(bookStatus);
    }

    public BookStatus getBookSettings(String bookCode) {
        BookStatusId bookStatusId = new BookStatusId();
        bookStatusId.setBookCode(bookCode);
        bookStatusId.setNvId(SecurityUtils.getCurrentNvId());
        return bookStatusRepositories.findById(bookStatusId).orElse(new BookStatus());
    }

    public boolean saveBookSettings(String bookCode, BookStatus settings) {
        try {
            BookStatusId bookStatusId = new BookStatusId();
            bookStatusId.setBookCode(bookCode);
        bookStatusId.setNvId(SecurityUtils.getCurrentNvId());
            settings.setBookStatusId(bookStatusId);
            bookStatusRepositories.save(settings);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public void setFilenameTag(List<Book> bookList) {

        List<BookTag> bookTags = new ArrayList<>();
        for (Book book : bookList) {
            String text = book.getFilename();
            text = text.replaceAll("\\.zip", "");
            // 대괄호 안의 텍스트 추출 (괄호 포함)
            Map<String, List<String>> result = extractText(text);

            List<String> tags = result.get("tags");
            List<String> filteredTags = tags.stream()
                    .filter(tag -> !isNumeric(tag)) // 숫자로만 이루어진 문자열이 아닌 것만 필터링
                    .collect(Collectors.toList());

            String subject = result.get("subject").get(0);

            // System.out.println(filteredTags);
            // System.out.println(subject);
            filteredTags.stream().filter(tag -> !bookTagRepositories.existsByTagValueAndBookCode(tag.toLowerCase(),
                    book.getBookcode())).forEach(d -> {
                        BookTag bookTag = new BookTag();
                        bookTag.setBookCode(book.getBookcode());
                        bookTag.setTagName("");
                        bookTag.setTagValue(d.toLowerCase());
                        bookTag.setSeq(0);
                        bookTags.add(bookTag);
                    });

            book.setTagGen(1);
            book.setBookSubject(subject);
        }
        bookTagRepositories.saveAll(bookTags);
        this.saveAll(bookList);
    }

    public static boolean isNumeric(String str) {
        if (str == null || str.isEmpty()) {
            return false;
        }
        for (char c : str.toCharArray()) {
            if (!Character.isDigit(c)) {
                return false;
            }
        }
        return true;
    }

    public void setFolderTag(List<Book> bookList) {

        List<BookTag> bookTags = new ArrayList<>();
        for (Book book : bookList) {
            // 업로드 폴더 경로는 태그 추출에서 제외
            String folder = book.getFileFolder();
            if (folder == null || folder.isEmpty() || folder.startsWith("/upload") || folder.startsWith("upload")) {
                continue;
            }
            String[] tags = folder.split("/");
            for (String tag : tags) {
                if (!tag.isEmpty()) {
                    BookTag bookTag = new BookTag();
                    bookTag.setBookCode(book.getBookcode());
                    bookTag.setTagName("");
                    bookTag.setTagValue(tag);
                    bookTag.setSeq(0);
                    bookTags.add(bookTag);
                    log.debug("폴더 태그 추가: {}", tag);
                }
            }
            // System.out.println(book.getFileFolder());
        }
        this.bookTagSaveAll(bookTags);
    }

    public static Map<String, List<String>> extractText(String text) {
        List<String> tags = new ArrayList<>();

        // 대괄호([]) 안의 내용 찾기
        Matcher squareMatcher = Pattern.compile("\\[([^\\[\\]]+)\\]").matcher(text);
        while (squareMatcher.find()) {
            tags.add(squareMatcher.group(1));
        }

        // 중괄호 스타일 대괄호(【】) 안의 내용 찾기
        Matcher curlyMatcher = Pattern.compile("【([^【】]+)】").matcher(text);
        while (curlyMatcher.find()) {
            tags.add(curlyMatcher.group(1));
        }

        // 괄호(()) 안의 내용 찾기
        Matcher parenthesisMatcher = Pattern.compile("\\(([^()]+)\\)").matcher(text);
        while (parenthesisMatcher.find()) {
            tags.add(parenthesisMatcher.group(1));
        }

        // 제목(괄호, 대괄호, 중괄호 제거 후 남은 텍스트)
        String title = text.replaceAll("[\\[\\]【】()]", ""); // 괄호 제거
        for (String match : tags) {
            title = title.replace(match, "").trim();
        }

        // 결과 저장
        Map<String, List<String>> result = new HashMap<>();
        result.put("tags", tags);
        result.put("subject", Collections.singletonList(title));

        return result;
    }

    public boolean reprocessZip(String bookCode) {
        Book book = bookRepositories.findBookByBookcode(bookCode).orElse(null);
        BookDTO bookDto = bookRepositories.findByBookcode(bookCode);
        if (book == null || bookDto == null || bookDto.getFilepath() == null)
            return false;

        Path original = Paths.get(bookDto.getFilepath()).toAbsolutePath().normalize();
        if (!Files.isRegularFile(original, LinkOption.NOFOLLOW_LINKS))
            return false;

        Path tempDir = Paths.get(workingDirectory, "temp", "reprocess", bookCode).normalize();
        Path replacement = original.resolveSibling(original.getFileName() + ".reprocessed.tmp");
        Path backup = original.resolveSibling(original.getFileName() + ".bak." + UUID.randomUUID());
        boolean originalMoved = false;

        deleteFolder(tempDir.toFile());

        try {
            Files.createDirectories(tempDir);
            Files.deleteIfExists(replacement);

            net.lingala.zip4j.ZipFile sourceArchive = new net.lingala.zip4j.ZipFile(original.toFile());
            if (!sourceArchive.isValidZipFile() || sourceArchive.isEncrypted()) {
                return false;
            }
            sourceArchive.extractAll(tempDir.toString());

            try (OutputStream fileOutput = Files.newOutputStream(replacement, StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE);
                    ZipOutputStream zipOutput = new ZipOutputStream(fileOutput);
                    Stream<Path> extractedPaths = Files.walk(tempDir)) {
                for (Path extracted : extractedPaths.sorted().toList()) {
                    if (!Files.isRegularFile(extracted, LinkOption.NOFOLLOW_LINKS)) {
                        continue;
                    }
                    String entryName = tempDir.relativize(extracted).toString().replace(File.separatorChar, '/');
                    ZipEntry entry = new ZipEntry(entryName);
                    entry.setTime(Files.getLastModifiedTime(extracted, LinkOption.NOFOLLOW_LINKS).toMillis());
                    zipOutput.putNextEntry(entry);
                    Files.copy(extracted, zipOutput);
                    zipOutput.closeEntry();
                }
            }

            net.lingala.zip4j.ZipFile rebuiltArchive = new net.lingala.zip4j.ZipFile(replacement.toFile());
            if (!rebuiltArchive.isValidZipFile() || Files.size(replacement) == 0) {
                throw new IOException("재생성된 ZIP 파일 검증에 실패했습니다.");
            }

            moveAtomically(original, backup);
            originalMoved = true;
            moveAtomically(replacement, original);
            Files.deleteIfExists(backup);
            originalMoved = false;

            book.setFilesize(Files.size(original));
            book.setLast_modify_date(Files.getLastModifiedTime(original).toMillis());
            book.setMD5(new FileHashCalculator(original.toString()).getMD5());
            bookRepositories.save(book);
            return true;
        } catch (Exception e) {
            log.error("ZIP 재처리 실패: {}", bookCode, e);
            if (originalMoved && Files.exists(backup)) {
                try {
                    Files.deleteIfExists(original);
                    moveAtomically(backup, original);
                } catch (IOException restoreError) {
                    log.error("ZIP 원본 복구 실패: {}", original, restoreError);
                }
            }
        } finally {
            try {
                Files.deleteIfExists(replacement);
            } catch (IOException cleanupError) {
                log.warn("ZIP 임시 파일 정리 실패: {}", replacement, cleanupError);
            }
            deleteFolder(tempDir.toFile());
        }
        return false;
    }

    private void moveAtomically(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target);
        }
    }

    public int uploadFiles(List<MultipartFile> files, int libIdx) {
        BookLibrary library = bookLibraryRepositories.findById(libIdx).orElse(null);
        if (library == null) {
            throw new IllegalArgumentException("존재하지 않는 라이브러리입니다.");
        }

        java.time.LocalDate now = java.time.LocalDate.now();
        String year = String.valueOf(now.getYear());
        String month = String.format("%02d", now.getMonthValue());

        Path libraryRoot;
        Path uploadDir;
        try {
            libraryRoot = Paths.get(library.getPath()).toRealPath();
            if (!Files.isDirectory(libraryRoot) || !Files.isReadable(libraryRoot)) {
                throw new IllegalArgumentException("라이브러리 경로를 읽을 수 없습니다.");
            }
            uploadDir = libraryRoot.resolve(Paths.get("upload", year, month)).normalize();
            if (!uploadDir.startsWith(libraryRoot)) {
                throw new IllegalArgumentException("허용되지 않은 업로드 경로입니다.");
            }
            Files.createDirectories(uploadDir);
            uploadDir = uploadDir.toRealPath();
        } catch (IOException e) {
            throw new IllegalStateException("업로드 경로를 준비할 수 없습니다.", e);
        }

        List<String> uploadedFilePaths = new ArrayList<>();
        for (MultipartFile file : files) {
            try {
                String originalFilename = file.getOriginalFilename();
                if (originalFilename == null || originalFilename.isBlank() || file.isEmpty())
                    continue;
                String submittedName = originalFilename.replace('\\', '/');
                String baseName = submittedName.substring(submittedName.lastIndexOf('/') + 1);
                String normalizedFilename = Normalizer.normalize(baseName, Normalizer.Form.NFC);
                String lowerFilename = normalizedFilename.toLowerCase(Locale.ROOT);
                if (normalizedFilename.isBlank()
                        || SUPPORTED_ARCHIVE_EXTENSIONS.stream().noneMatch(lowerFilename::endsWith)) {
                    log.warn("지원하지 않는 업로드 파일 제외: {}", originalFilename);
                    continue;
                }

                Path destination = uploadDir.resolve(normalizedFilename).normalize();
                if (!destination.getParent().equals(uploadDir)) {
                    log.warn("허용되지 않은 업로드 파일명 제외: {}", originalFilename);
                    continue;
                }
                try (InputStream input = file.getInputStream();
                        OutputStream output = Files.newOutputStream(destination, StandardOpenOption.CREATE_NEW,
                                StandardOpenOption.WRITE)) {
                    input.transferTo(output);
                }
                uploadedFilePaths.add(destination.toRealPath().toString());
                log.info("파일 업로드 성공: {}", destination);
            } catch (FileAlreadyExistsException e) {
                log.warn("동일한 이름의 업로드 파일이 이미 존재함: {}", file.getOriginalFilename());
            } catch (IOException e) {
                log.error("파일 업로드 실패: {}", file.getOriginalFilename(), e);
            }
        }

        // 업로드 완료 후 배경에서 스캔 및 태그 지정 실행 (비동기)
        if (!uploadedFilePaths.isEmpty()) {
            CompletableFuture.runAsync(() -> afterUploadTask(libIdx, uploadedFilePaths));
        }
        return uploadedFilePaths.size();
    }

    private void afterUploadTask(int libIdx, List<String> uploadedFilePaths) {
        try {
            BookLibrary library = bookLibraryRepositories.findById(libIdx).orElse(null);
            if (library == null)
                return;

            messagingTemplate.convertAndSend("/topic/file-processing", "업로드 파일 스캔 시작...");

            // 업로드 폴더만 대상으로 스캔 실행하되, 경로는 라이브러리 루트 기준
            File libRootDir = new File(library.getPath());
            List<BookDTO> registeredBooks = bookRepositories.findByLibIdx(libIdx);
            List<String> supportedExtensions = Arrays.asList(".zip", ".rar", ".7z");

            List<Book> newBooks = new ArrayList<>();
            for (String filePath : uploadedFilePaths) {
                File file = new File(filePath);
                Book newBook = registerSingleFile(libRootDir, file, registeredBooks, supportedExtensions, libIdx,
                        !library.isFolderType());
                if (newBook != null) {
                    newBooks.add(newBook);
                }
            }

            if (library.isFolderType()) {
                Map<File, List<File>> filesByFolder = uploadedFilePaths.stream()
                        .map(File::new)
                        .collect(Collectors.groupingBy(File::getParentFile));
                for (File folder : filesByFolder.keySet()) {
                    File[] folderFiles = folder.listFiles(file -> file.isFile()
                            && isSupportedArchive(file.getName(), supportedExtensions));
                    if (folderFiles == null) {
                        continue;
                    }
                    List<String> orderedCodes = Arrays.stream(folderFiles)
                            .sorted(Comparator.comparing(File::getName, NaturalFilenameComparator.INSTANCE))
                            .map(file -> {
                                try {
                                    return findRegisteredBookCode(libRootDir, file, registeredBooks).orElse(null);
                                } catch (IOException e) {
                                    log.warn("업로드 파일 경로 확인 실패: {}", file, e);
                                    return null;
                                }
                            })
                            .filter(Objects::nonNull)
                            .toList();
                    if (!orderedCodes.isEmpty()) {
                        bookGroupService.synchronizeFolderGroup(folder.getName(), orderedCodes);
                    }
                }
            }

            if (!newBooks.isEmpty()) {
                // addBookToGroup에 의해 업데이트된 최신 버전을 가져오기 위해 다시 조회
                List<String> codes = newBooks.stream().map(Book::getBookcode).collect(Collectors.toList());
                List<Book> freshBooks = bookRepositories.findByBookcodeIn(codes);

                messagingTemplate.convertAndSend("/topic/file-processing", freshBooks.size() + "개의 파일 태그 생성 중...");
                setFolderTag(freshBooks);
                setFilenameTag(freshBooks);
            }

            messagingTemplate.convertAndSend("/topic/file-processing", "업로드 파일 처리 완료");
        } catch (Exception e) {
            log.error("업로드 후속 처리 오류", e);
            messagingTemplate.convertAndSend("/topic/file-processing", "후속 처리 중 오류 발생: " + e.getMessage());
        }
    }

    @Transactional
    public void normalizeAllFilenames() {
        log.info("기존 파일명 정규화 시작...");
        normalizeFilenames(bookRepositories.findAll());
    }

    private void normalizeFilenames(List<Book> books) {
        List<Book> toUpdate = new ArrayList<>();

        for (Book book : books) {
            String filename = book.getFilename();
            if (filename != null) {
                String normalized = Normalizer.normalize(filename, Normalizer.Form.NFC);
                if (!filename.equals(normalized)) {
                    log.info("정규화 필요한 파일명 발견: {} -> {}", filename, normalized);
                    book.setFilename(normalized);
                    toUpdate.add(book);
                }
            }
        }

        if (!toUpdate.isEmpty()) {
            bookRepositories.saveAll(toUpdate);
            log.info("{} 개의 파일명을 정규화했습니다.", toUpdate.size());
        } else {
            log.info("정규화가 필요한 파일명이 없습니다.");
        }
    }
}
