package com.fnthero.manhwa.service;

import com.fnthero.manhwa.dto.BookDTO;
import com.fnthero.manhwa.dto.CompressDTO;
import com.fnthero.manhwa.dto.CompressFileInfo;
import com.fnthero.manhwa.lib.FilenameComparator;
import com.fnthero.manhwa.lib.SecurityUtils;
import com.fnthero.manhwa.models.BookPage;
import com.fnthero.manhwa.repositories.BookPageRepositories;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class ZipService {

    final private ThumbService thumbService;
    final private BookPageRepositories bookPageRepositories;
    final private ResourceLoader resourceLoader;
    private final ConcurrentHashMap<String, Object> extractionLocks = new ConcurrentHashMap<>();
    String workingDirectory = System.getProperty("user.dir");

    private Object getExtractionLock(String key) {
        return extractionLocks.computeIfAbsent(key, k -> new Object());
    }

    public ZipService(ThumbService thumbService, BookPageRepositories bookPageRepositories,
            ResourceLoader resourceLoader) {
        this.thumbService = thumbService;
        this.bookPageRepositories = bookPageRepositories;
        this.resourceLoader = resourceLoader;
    }

    public List<BookPage> list(CompressDTO compressDTO, String bookCode) {
        List<BookPage> zipList = new ArrayList<>();
        try {
            List<CompressFileInfo> compressFileInfoList = compressDTO.getCompressFileInfoList();
            if (compressFileInfoList == null) {
                return zipList;
            }
            int page = 0;
            Collections.sort(compressFileInfoList, new FilenameComparator());
            for (CompressFileInfo compressFileInfo : compressFileInfoList) {
                String fileName = compressFileInfo.getFileName();
                if (fileName == null)
                    continue;
                fileName = java.text.Normalizer.normalize(fileName, java.text.Normalizer.Form.NFC);

                // _MACOSX 디렉토리의 파일은 제외
                if (fileName.contains("__MACOSX") || fileName.startsWith("._")) {
                    continue;
                }

                if (!compressFileInfo.isDirectory() && isImage(fileName)) {
                    BookPage bookPage = new BookPage();
                    bookPage.setBookcode(bookCode);
                    bookPage.setFile_name(fileName);
                    bookPage.setSize(compressFileInfo.getUncompressedSize());
                    bookPage.setPage(page++);
                    zipList.add(bookPage);
                }
            }
        } catch (Exception e) {
            log.error("압축 파일 목록 추출 오류: {}", e.getMessage(), e);
        }
        return zipList;
    }

    public ResponseEntity<byte[]> getFile(BookDTO book, int no) throws IOException {
        if (book == null || no < 0) {
            return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
        }
        String nvId = SecurityUtils.getCurrentNvId();
        String outputFolderPath = workingDirectory + "/temp/" + nvId + "/" + book.getBookcode() + "/pic";
        File outputFolder = new File(outputFolderPath);
        if (!outputFolder.exists()) {
            outputFolder.mkdirs();
        }

        // 1. 페이지 정보 가져오기 (메모리 -> DB 순)
        List<BookPage> fileList = book.getBookPage();
        if (fileList == null || fileList.isEmpty() || fileList.size() <= no) {
            fileList = bookPageRepositories.findByBookcode(book.getBookcode());
        }

        // 2. 이미 페이지 정보를 알고 있다면 캐시 파일 존재 여부 먼저 확인 (압축파일 안 열고 즉시 반환)
        if (fileList != null && fileList.size() > no) {
            String fileName = fileList.get(no).getFile_name();
            String fileExt = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
            File cachedFile = new File(outputFolderPath, "file_" + no + "." + fileExt);
            if (cachedFile.exists() && cachedFile.length() > 0) {
                return getResponseEntity(cachedFile, fileExt);
            }
        }

        // 3. 캐시가 없으면 압축 파일에서 추출 (동일 페이지 동시 추출 경합 방지 및 임시 파일 원자적 교체)
        synchronized (getExtractionLock("file:" + nvId + ":" + book.getBookcode() + ":" + no)) {
            if (fileList != null && fileList.size() > no) {
                String fileName = fileList.get(no).getFile_name();
                String fileExt = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
                File cachedFile = new File(outputFolderPath, "file_" + no + "." + fileExt);
                if (cachedFile.exists() && cachedFile.length() > 0) {
                    return getResponseEntity(cachedFile, fileExt);
                }
            }

            File tempDestination = null;
            try (CompressDTO compressDTO = openCompressFile(book.getFilepath())) {
                if (fileList == null || fileList.isEmpty()) {
                    fileList = list(compressDTO, book.getBookcode());
                }

                if (fileList == null || fileList.isEmpty() || fileList.size() <= no) {
                    log.warn("압축 파일 내에서 이미지를 찾을 수 없음: {}, page: {}", book.getFilepath(), no);
                    return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
                }

                String fileName = fileList.get(no).getFile_name();
                String fileExt = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
                String fileNameNo = "file_" + no + "." + fileExt;
                File entryDestination = new File(outputFolderPath, fileNameNo);
                tempDestination = new File(outputFolderPath, fileNameNo + ".tmp." + UUID.randomUUID());

                compressDTO.writeFile(fileName, tempDestination);

                if (!tempDestination.exists() || tempDestination.length() == 0) {
                    log.error("파일 압축 해제 실패: {}", fileName);
                    return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
                }

                Files.move(tempDestination.toPath(), entryDestination.toPath(), StandardCopyOption.REPLACE_EXISTING);
                return getResponseEntity(entryDestination, fileExt);
            } catch (Exception e) {
                log.error("getFile 처리 오류: book={}, page={}", book.getBookcode(), no, e);
                return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
            } finally {
                if (tempDestination != null && tempDestination.exists()) {
                    tempDestination.delete();
                }
            }
        }
    }

    public ResponseEntity<byte[]> getThumb(BookDTO book, int no) throws IOException {
        if (book == null || no < 0) {
            return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
        }
        String outputFolderPath = workingDirectory + "/temp/thumb/" + book.getBookcode();
        File outputFolder = new File(outputFolderPath);
        if (!outputFolder.exists()) {
            outputFolder.mkdirs();
        }

        String fileNameNo = book.getBookcode() + "_" + no + ".png"; // 캐시된 썸네일 파일명
        File entryDestination = new File(outputFolderPath, fileNameNo);

        // 🔹 캐시된 썸네일이 정상적으로 존재하면 압축 파일을 열지 않고 즉시 반환
        if (entryDestination.exists() && entryDestination.length() > 0) {
            return getResponseEntity(entryDestination, "png");
        }

        // 🔹 캐시가 없을 때만 압축 파일에서 이미지 추출 및 썸네일 생성 (동일 썸네일 경합 방지)
        synchronized (getExtractionLock("thumb:" + book.getBookcode() + ":" + no)) {
            if (entryDestination.exists() && entryDestination.length() > 0) {
                return getResponseEntity(entryDestination, "png");
            }

            File tempDestination = new File(outputFolderPath, fileNameNo + ".tmp." + UUID.randomUUID());
            try (CompressDTO compressDTO = new CompressDTO(book.getFilepath(), resourceLoader)) {
                List<BookPage> fileList = list(compressDTO, book.getBookcode());

                if (fileList == null || fileList.isEmpty() || no >= fileList.size()) {
                    log.warn("썸네일 생성 불가 (파일 목록 부족): {}", book.getFilepath());
                    return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
                }

                String fileName = fileList.get(no).getFile_name();
                String normalizedFileName = java.text.Normalizer.normalize(fileName, java.text.Normalizer.Form.NFC);

                if (compressDTO.getCompressFileInfoList() == null ||
                        compressDTO.getCompressFileInfoList().stream()
                                .noneMatch(info -> info.getFileName() != null &&
                                        java.text.Normalizer.normalize(info.getFileName(), java.text.Normalizer.Form.NFC)
                                                .equals(normalizedFileName))) {
                    return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
                }

                try (InputStream entryInputStream = compressDTO.getInputStream(fileName);
                        OutputStream entryOutputStream = new FileOutputStream(tempDestination, false)) {
                    thumbService.createThumbnail(entryInputStream, entryOutputStream, 208, 302);
                }

                if (!tempDestination.exists() || tempDestination.length() == 0) {
                    log.error("썸네일 생성 실패: {}", entryDestination.getAbsolutePath());
                    return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
                }

                Files.move(tempDestination.toPath(), entryDestination.toPath(), StandardCopyOption.REPLACE_EXISTING);
                return getResponseEntity(entryDestination, "png");
            } catch (Exception e) {
                log.error("썸네일 처리 오류: {}", book.getBookcode(), e);
                return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
            } finally {
                if (tempDestination.exists()) {
                    tempDestination.delete();
                }
            }
        }
    }

    // 🔹 파일을 ResponseEntity로 변환하는 헬퍼 메서드 (MIME Type & Cache-Control 적용)
    private ResponseEntity<byte[]> getResponseEntity(File file, String fileExt) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] fileByte = IOUtils.toByteArray(fis);
            HttpHeaders headers = new HttpHeaders();
            MediaType mediaType = setContentType("file." + fileExt);
            headers.setContentType(mediaType != null ? mediaType : MediaType.APPLICATION_OCTET_STREAM);
            // 7일간 브라우저 캐싱 허용 & ETag 설정
            headers.setCacheControl("public, max-age=604800, must-revalidate");
            headers.setETag("\"" + file.lastModified() + "-" + file.length() + "\"");
            return new ResponseEntity<>(fileByte, headers, HttpStatus.OK);
        }
    }

    public boolean isImage(String fileName) {
        if (fileName == null) return false;
        String lower = fileName.toLowerCase();
        return lower.endsWith(".jpg") ||
                lower.endsWith(".jpeg") ||
                lower.endsWith(".png") ||
                lower.endsWith(".bmp") ||
                lower.endsWith(".webp") ||
                lower.endsWith(".gif");
    }

    public MediaType setContentType(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        String ext = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
        return switch (ext) {
            case "jpg", "jpeg" -> MediaType.IMAGE_JPEG;
            case "png" -> MediaType.IMAGE_PNG;
            case "bmp" -> new MediaType("image", "bmp");
            case "webp" -> new MediaType("image", "webp");
            case "gif" -> MediaType.IMAGE_GIF;
            default -> MediaType.APPLICATION_OCTET_STREAM;
        };
    }

    public CompressDTO openCompressFile(String filePath) {
        return new CompressDTO(filePath, resourceLoader);
    }
}
