package com.fnthero.manhwa.controller;

import com.fnthero.manhwa.component.ApplicationStartup;
import com.fnthero.manhwa.dto.BookDTO;
import com.fnthero.manhwa.dto.BookLibaryDTO;
import com.fnthero.manhwa.jwt.JwtRequest;
import com.fnthero.manhwa.jwt.JwtResponse;
import com.fnthero.manhwa.jwt.JwtTokenUtil;
import com.fnthero.manhwa.lib.SecurityUtils;
import com.fnthero.manhwa.models.*;
import com.fnthero.manhwa.models.id.BookReadId;
import com.fnthero.manhwa.service.*;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.util.*;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@Controller
@RequiredArgsConstructor
public class MainController {
    final private AuthenticationManager authenticationManager;

    private final JwtTokenUtil jwtTokenUtil;
    private final BookService bookService;
    private final BookLibraryService bookLibraryService;
    private final ZipService zipService;
    private final MemberService memberService;
    private final LoginService loginService;
    private final ApplicationStartup applicationStartup;

    // @GetMapping("")
    // public String idx() {
    // return "forward:/static/index.html";
    // }
    // @GetMapping("/")
    // public String index() {
    // System.out.println("테스트");
    // return "forward:/static/index.html";
    // }

    @GetMapping("/api/filelist")
    @ResponseBody
    public List<Book> list() throws IOException {
        String workingDirectory = System.getProperty("user.dir");
        File folder = new File("/Volumes/home/man");
        List<Book> fileList = new ArrayList<>();
        if (folder.exists() && folder.isDirectory()) {
            File[] files = folder.listFiles();
            if (files != null) {
                int i = 0;
                for (File file : files) {
                    String fileName = file.getName();
                    String fileExt = fileName.substring(fileName.lastIndexOf(".") + 1);
                    System.out.println(i + "/" + files.length + ":" + fileExt);
                    // if (file.isFile() && file.getName().toLowerCase().endsWith(".zip")) {
                    // Book book=fileService.BookEntity(file);
                    // if(!fileService.findFilePath(book)) {
                    // fileList.add(book);
                    // }
                    // }
                    i++;
                }
                // if(!fileList.isEmpty()) {
                // fileList=fileService.saveAll(fileList);
                // }

            }
        }

        return fileList;

    }

    @RequestMapping("/api/list")
    @ResponseBody
    public Page<BookDTO> bookList(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(value = "sort", required = false) String sort, // String 배열로 받음
            @RequestParam(required = false, defaultValue = "0") int lib_idx,
            String path,
            @RequestParam(required = false) List<String> tags,
            @RequestParam(name = "search_str", required = false, defaultValue = "") String searchStr,
            @RequestParam(required = false) Long seed) {

        List<Sort.Order> orders = new ArrayList<>();
        if (sort != null && !sort.isEmpty()) {
            // for (String sortParam : sort) {
            String[] parts = sort.split(",");
            if (parts.length == 2) {
                String property = parts[0];
                String direction = parts[1].toLowerCase();
                if (property.equals("random")) {
                    property = "_random";
                }
                if ("asc".equals(direction)) {
                    orders.add(Sort.Order.asc(property));
                } else if ("desc".equals(direction)) {
                    orders.add(Sort.Order.desc(property));
                }
            } else if (parts.length == 1 && "random".equals(parts[0])) {
                orders.add(Sort.Order.by("_random"));
            }
            // }
        } else {
            orders.add(Sort.Order.desc("idx")); // 기본 정렬 (등록 최신순)
        }

        Sort pageableSort = Sort.by(orders);
        Pageable pageable = PageRequest.of(page, size, pageableSort);
        return bookService.list(pageable, lib_idx, path, searchStr, tags, seed);
    }

    @GetMapping("/api/book/{bookcode:.+}")
    @ResponseBody
    public BookDTO getBookInfo(@PathVariable("bookcode") String bookcode) throws IOException {
        BookDTO book = bookService.view(bookcode, true);
        return book;
    }

    @GetMapping("/api/book/{bookcode:.+}/detail")
    @ResponseBody
    public BookDTO getBookDetail(@PathVariable("bookcode") String bookcode) throws IOException {
        BookDTO book = bookService.view(bookcode, false);
        return book;
    }

    @GetMapping("/api/book/{bookcode:.+}/page")
    @ResponseBody
    public ResponseEntity<Object> updateBookReadPage(@PathVariable("bookcode") String bookCode,
            @RequestParam("page") int page,
            @RequestParam("first_even") boolean first_even)
            throws IOException {
        BookRead bookRead = new BookRead();
        BookReadId bookReadId = new BookReadId();
        bookReadId.setBookCode(bookCode);
        bookReadId.setNvId(SecurityUtils.getCurrentNvId());
        bookRead.setBookReadId(bookReadId);
        bookRead.setPage(page);
        bookRead.setFirstEven(first_even);

        boolean result = bookService.pageUpdate(bookRead);
        if (result) {
            return ResponseEntity.status(HttpStatus.OK).body(new ResponseMessage(result, "", bookRead));
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ResponseMessage(false, ""));
        }

    }

    @GetMapping("/api/book/{bookcode:.+}/pageReload")
    @ResponseBody
    public List<BookPage> bookPageReload(@PathVariable("bookcode") String bookCode) throws IOException {
        BookDTO book = bookService.view(bookCode, false);
        if (book == null) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND, "Book not found");
        }

        // 압축이 풀린 이미지 파일 삭제 (경로 탐색 방지)
        String workingDirectory = System.getProperty("user.dir");
        java.nio.file.Path userTempRoot = java.nio.file.Paths.get(workingDirectory, "temp", SecurityUtils.getCurrentNvId())
                .toAbsolutePath().normalize();
        java.nio.file.Path outputPath = userTempRoot.resolve(book.getBookcode()).resolve("pic").normalize();
        if (!outputPath.startsWith(userTempRoot)) {
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid bookCode");
        }
        File outputFolder = outputPath.toFile();

        if (outputFolder.exists() && outputFolder.isDirectory()) {
            File[] files = outputFolder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.getName().startsWith("file_")) {
                        file.delete();
                    }
                }
            }
        }

        return book.getBookPage();
    }

    @GetMapping("/api/book/reload")
    public ResponseEntity<Object> reloadBook(@RequestParam("lib_idx") int libIdx) {
        bookService.starter(libIdx);
        return ResponseEntity.status(HttpStatus.OK).body(new ResponseMessage(true, ""));
    }

    @GetMapping("/api/book/{bookcode:.+}/thumb/{no}")
    @ResponseBody
    public ResponseEntity<byte[]> bookThumbView(@PathVariable("bookcode") String bookCode, @PathVariable("no") int no)
            throws IOException {

        BookDTO book = bookService.view(bookCode, false);
        if (book == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        return zipService.getThumb(book, no);
    }

    @GetMapping("/api/book/{bookcode:.+}/{no}")
    @ResponseBody
    public ResponseEntity<byte[]> bookImageView(@PathVariable("bookcode") String bookCode, @PathVariable("no") int no)
            throws IOException {
        BookDTO book = bookService.view(bookCode, true);
        if (book == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        return zipService.getFile(book, no);
    }

    @PostMapping("/api/book/pageUpdate")
    @ResponseBody
    public List<BookPage> updateBookPageSize(@RequestBody List<BookPage> bookPageList) throws IOException {
        if (bookPageList == null || bookPageList.isEmpty())
            return new ArrayList<>();

        String bookCode = bookPageList.get(0).getBookcode();
        bookService.fileDeleteAll(bookCode);

        return bookService.bookPageSizeUpdate(bookPageList);
    }

    @PostMapping("/api/member/join")
    @ResponseBody
    public ResponseEntity<Object> signIn(@RequestBody Member member) {
        if (member == null || member.getNvId() == null || member.getNvId().isBlank()
                || member.getNvPass() == null || member.getNvPass().isBlank()
                || member.getNvName() == null || member.getNvName().isBlank()) {
            return ResponseEntity.badRequest().body(new ResponseMessage(false, "필수 회원 정보가 누락되었습니다."));
        }

        synchronized (applicationStartup) {
            boolean firstRun = applicationStartup.getFirstRun();
            boolean currentUserIsAdmin = SecurityUtils.getCurrentMember()
                    .map(current -> Arrays.stream(current.getAuth().split(","))
                            .anyMatch("ADMIN"::equals))
                    .orElse(false);

            if (!firstRun && !currentUserIsAdmin) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(new ResponseMessage(false, "관리자만 사용자를 등록할 수 있습니다."));
            }

            // 클라이언트가 PK나 권한을 주입해 기존 계정 또는 관리자 권한을 덮어쓰지 못하게 한다.
            member.setIdx(0);
            member.setAuth(firstRun ? "USER,ADMIN" : "USER");
            boolean result = memberService.insert(member);
            if (!result) {
                return ResponseEntity.badRequest().body(new ResponseMessage(false, "회원 등록에 실패했습니다."));
            }
            if (firstRun) {
                applicationStartup.setFirstRun(false);
            }
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(new ResponseMessage(true, "회원 등록이 완료되었습니다."));
        }
    }

    @PostMapping("/api/member/login")
    @ResponseBody
    public ResponseEntity<Object> login(@RequestBody JwtRequest authenticationRequest) {
        if (authenticationRequest == null || authenticationRequest.getNvId() == null || authenticationRequest.getNvPass() == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseMessage(false, "아이디와 비밀번호를 입력해 주세요."));
        }
        try {
            authenticate(authenticationRequest.getNvId(), authenticationRequest.getNvPass());
        } catch (DisabledException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ResponseMessage(false, "비활성화된 계정입니다."));
        } catch (BadCredentialsException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ResponseMessage(false, "아이디 또는 비밀번호가 올바르지 않습니다."));
        }

        UserDetails userDetails = loginService.loadUserByUsername(authenticationRequest.getNvId());

        final String token = "Bearer " + jwtTokenUtil.generateToken(userDetails);

        return ResponseEntity.ok(new JwtResponse(token));
    }

    @GetMapping("/api/isFirst")
    @ResponseBody
    public ResponseEntity<Object> isFirst() {
        return ResponseEntity.ok(applicationStartup.getFirstRun());
    }

    @GetMapping("/api/member/check")
    @ResponseBody
    public ResponseEntity<Object> check() {
        return SecurityUtils.getCurrentMember()
                .<ResponseEntity<Object>>map(member -> ResponseEntity.ok(new ResponseMessage(true, "", member)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(new ResponseMessage(false, "Unauthorized")));
    }

    @GetMapping("/api/library")
    @ResponseBody
    public BookLibaryDTO libraryList() {
        BookLibaryDTO bookLibaryDTO = new BookLibaryDTO();
        bookLibaryDTO.setBookLibraryList(bookLibraryService.list());
        // bookLibaryDTO.setTagList(bookService.bookTagValueList());
        bookLibaryDTO.setTagCountList(bookService.bookTagValueCountList());
        return bookLibaryDTO;
    }

    @PostMapping("/api/library")
    @ResponseBody
    public ResponseEntity<Object> libraryAdd(@RequestBody BookLibrary bookLibrary) {
        if (bookLibraryService.save(bookLibrary)) {
            return ResponseEntity.status(HttpStatus.OK).body(new ResponseMessage(true, ""));
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ResponseMessage(false, ""));
        }
    }

    @PostMapping("/api/book/{bookcode:.+}/tag")
    @ResponseBody
    public ResponseEntity<Object> addTag(@PathVariable("bookcode") String bookCode,
            @RequestBody Map<String, String> request) {
        String tagValue = request.get("tagValue");
        String tagName = request.get("tagName");
        bookService.addTag(bookCode, tagName, tagValue);
        return ResponseEntity.status(HttpStatus.OK).body(new ResponseMessage(true, ""));
        // } else {
        // return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new
        // ResponseMessage(false, ""));
        // }
    }

    @GetMapping("/api/book/{bookcode:.+}/settings")
    @ResponseBody
    public BookStatus getBookSettings(@PathVariable("bookcode") String bookCode) {
        return bookService.getBookSettings(bookCode);
    }

    @PostMapping("/api/book/{bookcode:.+}/settings")
    @ResponseBody
    public ResponseEntity<Object> saveBookSettings(@PathVariable("bookcode") String bookCode,
            @RequestBody BookStatus settings) {
        if (bookService.saveBookSettings(bookCode, settings)) {
            return ResponseEntity.status(HttpStatus.OK).body(new ResponseMessage(true, "", settings));
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ResponseMessage(false, ""));
        }
    }

    @PostMapping("/api/book/{bookcode:.+}/cover")
    @ResponseBody
    public ResponseEntity<Object> updateBookCover(@PathVariable("bookcode") String bookCode,
            @RequestParam("page") int page) {
        boolean result = bookService.updateMainPage(bookCode, page);
        if (result) {
            return ResponseEntity.status(HttpStatus.OK).body(new ResponseMessage(true, "표지가 변경되었습니다."));
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseMessage(false, "표지 변경 중 오류가 발생했습니다."));
        }
    }

    private void authenticate(String username, String password) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, password));
    }

    @DeleteMapping(value = "/api/book/{bookcode:.+}")
    @ResponseBody
    public ResponseEntity<Object> deleteBook(@PathVariable("bookcode") String bookCode) throws IOException {
        BookDTO book = bookService.view(bookCode, false);
        if (book == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ResponseMessage(false, "책을 찾을 수 없습니다."));
        }
        boolean result = bookService.delete(book.toBook());

        if (result) {
            return ResponseEntity.status(HttpStatus.OK).body(new ResponseMessage(true, "책이 삭제되었습니다."));
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new ResponseMessage(false, "책 삭제 중 오류가 발생했습니다."));
        }
    }

    @PostMapping("/api/book/{bookcode:.+}/reprocess")
    @ResponseBody
    public ResponseEntity<Object> reprocessBook(@PathVariable("bookcode") String bookCode) {
        boolean result = bookService.reprocessZip(bookCode);
        if (result) {
            return ResponseEntity.status(HttpStatus.OK).body(new ResponseMessage(true, "ZIP 재처리가 완료되었습니다."));
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ResponseMessage(false, "ZIP 재처리 중 오류가 발생했습니다."));
        }
    }

    @PostMapping("/api/book/upload")
    @ResponseBody
    public ResponseEntity<Object> uploadBooks(@RequestParam("files") List<MultipartFile> files,
            @RequestParam("libIdx") int libIdx) {
        try {
            int uploadedCount = bookService.uploadFiles(files, libIdx);
            if (uploadedCount == 0) {
                return ResponseEntity.badRequest()
                        .body(new ResponseMessage(false, "업로드할 수 있는 새 압축 파일이 없습니다."));
            }
            return ResponseEntity.status(HttpStatus.ACCEPTED)
                    .body(new ResponseMessage(true, uploadedCount + "개 파일의 후속 처리가 시작되었습니다."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(new ResponseMessage(false, e.getMessage()));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ResponseMessage(false, e.getMessage()));
        }
    }

}
