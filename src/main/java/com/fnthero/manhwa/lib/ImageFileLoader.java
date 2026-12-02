package com.fnthero.manhwa.lib;

import com.fnthero.manhwa.models.Book;
import com.fnthero.manhwa.models.BookPage;
import net.coobird.thumbnailator.Thumbnails;
import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.model.FileHeader;
import org.apache.commons.io.IOUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.io.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ImageFileLoader {
    String workingDirectory = System.getProperty("user.dir");

//    public List<BookPage> list(ZipFile zipFile, String bookCode)  {
//        List<BookPage> zipList=null;
//        try {
//            // Zip 파일 내부의 엔트리(파일) 목록 가져오기
//            zipList=new ArrayList<>();
//
//            List<FileHeader> fileHeaders=zipFile.getFileHeaders();
//            int page=0;
//            Collections.sort(fileHeaders, new FilenameComparator());
//            for(FileHeader fileHeader : fileHeaders) {
//
//                if(!fileHeader.isDirectory() && isImage(fileHeader.getFileName())) {
//                    BookPage bookPage=new BookPage();
//                    bookPage.setBookcode(bookCode);
//                    bookPage.setFile_name(fileHeader.getFileName());
//                    bookPage.setSize(fileHeader.getUncompressedSize());
//                    bookPage.setPage(page++);
//                    zipList.add(bookPage);
//                }
//            }
//        } catch (Exception e) {
//            System.out.println(e);
//        }
//
//        return zipList;
//
//    }

//    public ResponseEntity<byte[]> getThumb(Book book, int no) throws IOException {
//        String outputFolderPath = workingDirectory + "/temp/thumb/" + book.getBookcode();
//        File outputFolder = new File(outputFolderPath);
//        if (!outputFolder.exists()) {
//            outputFolder.mkdirs();
//        }
//
//        byte[] fileByte = null;
//        String fileNameNo = book.getBookcode() + "_" + no + ".png"; // 캐시된 썸네일 파일명
//        System.out.println(outputFolderPath+"/"+fileNameNo);
//
//        File entryDestination = new File(outputFolderPath, fileNameNo);
//
//        if (entryDestination.exists() && entryDestination.length() > 0) {
//            return getResponseEntity(entryDestination);
//        }
//        System.out.println("파일생성");
//
//        // 🔹 ZIP 파일에서 이미지 추출
//        try (ZipFile zipFile = new ZipFile(book.getFilepath())) {
//            List<BookPage> fileList = list(zipFile, book.getBookcode());
//
//            // 파일 리스트 확인 로그 추가
//            if (fileList.isEmpty() || no >= fileList.size()) {
//                return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
//            }
//
//            String fileName = fileList.get(no).getFile_name();
//            FileHeader fileHeader = zipFile.getFileHeader(fileName);
//            if (fileHeader == null) {
//                return new ResponseEntity<>(null, HttpStatus.NOT_FOUND);
//            }
//
//            // 🔹 파일 강제 덮어쓰기 (캐시된 파일이 잘못되었을 경우 대비)
//            try (InputStream entryInputStream = zipFile.getInputStream(fileHeader);
//                 OutputStream entryOutputStream = new FileOutputStream(entryDestination, false)) { // false = 덮어쓰기
//                Thumbnails.of(entryInputStream)
//                        .size(208, 302)
//                        .outputFormat("png")
//                        .toOutputStream(entryOutputStream);
//            }
//
//            int retryCount = 0;
//            while (!entryDestination.exists() || entryDestination.length() == 0) {
//                if (retryCount >= 5) {
//                    return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
//                }
//                Thread.sleep(10);
//                retryCount++;
//            }
//            return getResponseEntity(entryDestination);
//        } catch (Exception e) {
//            e.printStackTrace();
//            return new ResponseEntity<>(null, HttpStatus.INTERNAL_SERVER_ERROR);
//        }
//    }
    // 🔹 파일을 ResponseEntity로 변환하는 헬퍼 메서드
    private ResponseEntity<byte[]> getResponseEntity(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] fileByte = IOUtils.toByteArray(fis);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.IMAGE_PNG);
            return new ResponseEntity<>(fileByte, headers, HttpStatus.OK);
        }
    }

    public boolean isImage(String fileName)
    {
        return fileName.toLowerCase().endsWith(".jpg") ||
                fileName.toLowerCase().endsWith(".jpeg") ||
                fileName.toLowerCase().endsWith(".png") ||
                fileName.toLowerCase().endsWith(".bmp") ||
                fileName.toLowerCase().endsWith(".webp") ||
                fileName.toLowerCase().endsWith(".gif");
    }
}
