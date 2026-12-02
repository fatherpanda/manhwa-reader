package com.fnthero.manhwa.dto;

import com.github.junrar.Archive;
import com.github.junrar.exception.UnsupportedRarV5Exception;
import lombok.Data;
import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.io.inputstream.ZipInputStream;
import net.lingala.zip4j.model.FileHeader;
import net.sf.sevenzipjbinding.IInArchive;
import net.sf.sevenzipjbinding.SevenZip;
import net.sf.sevenzipjbinding.impl.RandomAccessFileInStream;
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;
import org.springframework.core.io.ResourceLoader;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Data
public class CompressDTO implements AutoCloseable {
    private static boolean isSevenZipAvailable = false;
    static {
        try {
            SevenZip.initSevenZipFromPlatformJAR();
            isSevenZipAvailable = true;
        } catch (Exception e) {
            System.err.println("SevenZipJBinding 초기화 실패 (Apple Silicon 등 미지원 플랫폼): " + e.getMessage());
            isSevenZipAvailable = false;
        }
    }

    ZipFile zipFile;
    SevenZFile sevenZFile;
    Archive rarFile;
    IInArchive seventhZipFile;
    RandomAccessFile rar5RandomAccessFile;
    List<CompressFileInfo> compressFileInfoList;
    String fileType = "";
    ResourceLoader resourceLoader;

    public CompressDTO(String filePath, ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
        String fileExt = filePath.substring(filePath.lastIndexOf(".") + 1).toLowerCase();
        File compressFile = new File(filePath);
        this.compressFileInfoList = new ArrayList<>();

        // 1. 확장자에 따른 우선 순위 시도
        if (tryOpen(compressFile, fileExt)) {
            return;
        }

        // 2. 실패 시 다른 형식으로 Fallback 시도
        String[] fallbackTypes = { "zip", "7z", "rar" };
        for (String type : fallbackTypes) {
            if (type.equals(fileExt))
                continue;
            if (tryOpen(compressFile, type)) {
                return;
            }
        }

        System.out.println("압축 파일을 열 수 없습니다: " + filePath);
    }

    private boolean tryOpen(File compressFile, String type) {
        List<CompressFileInfo> tempInfos = new ArrayList<>();
        try {
            if (type.equals("zip")) {
                ZipFile zFile = new ZipFile(compressFile);
                zFile.setCharset(StandardCharsets.UTF_8);
                if (!zFile.isValidZipFile()) {
                    zFile.close();
                    return false;
                }

                for (FileHeader fileHeader : zFile.getFileHeaders()) {
                    CompressFileInfo info = new CompressFileInfo();
                    info.setFileName(fileHeader.getFileName());
                    info.setDirectory(fileHeader.isDirectory());
                    info.setUncompressedSize(fileHeader.getUncompressedSize());
                    tempInfos.add(info);
                }
                this.setZipFile(zFile);
                this.setFileType("zip");
            } else if (type.equals("7z")) {
                SevenZFile sFile = new SevenZFile(compressFile);
                sFile.getEntries().forEach(entry -> {
                    CompressFileInfo info = new CompressFileInfo();
                    info.setFileName(entry.getName());
                    info.setDirectory(entry.isDirectory());
                    info.setUncompressedSize(entry.getSize());
                    tempInfos.add(info);
                });
                this.setSevenZFile(sFile);
                this.setFileType("7z");
            } else if (type.equals("rar")) {
                try {
                    Archive archive = new Archive(compressFile);
                    com.github.junrar.rarfile.FileHeader fileHeader;
                    while ((fileHeader = archive.nextFileHeader()) != null) {
                        CompressFileInfo info = new CompressFileInfo();
                        info.setFileName(fileHeader.getFileName());
                        info.setDirectory(fileHeader.isDirectory());
                        info.setUncompressedSize(fileHeader.getFullUnpackSize());
                        tempInfos.add(info);
                    }
                    this.rarFile = archive;
                    this.setFileType("rar");
                } catch (UnsupportedRarV5Exception e) {
                    if (!isSevenZipAvailable) {
                        System.err.println("RAR v5 파일이 감지되었으나 SevenZipJBinding을 사용할 수 없는 환경입니다.");
                        return false;
                    }
                    System.out.println("RAR v5 감지됨. SevenZipJBinding으로 처리를 시도합니다.");
                    RandomAccessFile raf = new RandomAccessFile(compressFile, "r");
                    this.rar5RandomAccessFile = raf;
                    IInArchive inArchive = SevenZip.openInArchive(null, new RandomAccessFileInStream(raf));
                    for (int i = 0; i < inArchive.getNumberOfItems(); i++) {
                        CompressFileInfo info = new CompressFileInfo();
                        info.setFileName((String) inArchive.getProperty(i, net.sf.sevenzipjbinding.PropID.PATH));
                        Boolean isDir = (Boolean) inArchive.getProperty(i, net.sf.sevenzipjbinding.PropID.IS_FOLDER);
                        info.setDirectory(isDir != null && isDir);
                        Long size = (Long) inArchive.getProperty(i, net.sf.sevenzipjbinding.PropID.SIZE);
                        info.setUncompressedSize(size != null ? size : 0L);
                        tempInfos.add(info);
                    }
                    this.seventhZipFile = inArchive;
                    this.setFileType("rar5");
                }
            }

            if (!tempInfos.isEmpty()) {
                this.setCompressFileInfoList(tempInfos);
                return true;
            }
        } catch (Exception e) {
            // 특정 에러(RAR v5 등)는 이미 위에서 처리했으나 그 외 예외는 안전하게 무시
        }
        closeQuietly();
        return false;
    }

    private void closeQuietly() {
        try {
            close();
        } catch (Exception ignored) {
        }
        this.zipFile = null;
        this.sevenZFile = null;
        this.rarFile = null;
        this.seventhZipFile = null;
        this.rar5RandomAccessFile = null;
        this.fileType = "";
    }

    private String normalizeName(String name) {
        return name == null ? "" : java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFC);
    }

    private FileHeader findZipFileHeader(String fileName) throws IOException {
        if (this.zipFile == null || fileName == null) {
            return null;
        }
        FileHeader direct = this.zipFile.getFileHeader(fileName);
        if (direct != null) {
            return direct;
        }
        String normalizedTarget = normalizeName(fileName);
        for (FileHeader header : this.zipFile.getFileHeaders()) {
            if (normalizeName(header.getFileName()).equals(normalizedTarget)) {
                return header;
            }
        }
        return null;
    }

    public void writeFile(String fileName, File entryDestination) {
        try {
            switch (this.getFileType()) {
                case "zip" -> {
                    if (!entryDestination.exists()) {
                        FileHeader header = findZipFileHeader(fileName);
                        if (header != null) {
                            try (ZipInputStream zipInputStream = this.zipFile.getInputStream(header);
                                    OutputStream entryOutputStream = new FileOutputStream(entryDestination)) {
                                byte[] buffer = new byte[64 * 1024]; // 64KB 버퍼로 확대
                                int bytesRead;
                                while ((bytesRead = zipInputStream.read(buffer)) != -1) {
                                    entryOutputStream.write(buffer, 0, bytesRead);
                                }
                            }
                        }
                    }
                }
                case "7z" -> {
                    if (!entryDestination.exists()) {
                        try (InputStream inputStream = getInputStream(fileName);
                                OutputStream entryOutputStream = new FileOutputStream(entryDestination)) {
                            byte[] buffer = new byte[64 * 1024];
                            int bytesRead;
                            while (inputStream != null && (bytesRead = inputStream.read(buffer)) != -1) {
                                entryOutputStream.write(buffer, 0, bytesRead);
                            }
                        }
                    }
                }
                case "rar" -> {
                    if (!entryDestination.exists()) {
                        try (InputStream inputStream = getInputStream(fileName);
                                OutputStream entryOutputStream = new FileOutputStream(entryDestination)) {
                            byte[] buffer = new byte[64 * 1024];
                            int bytesRead;
                            while (inputStream != null && (bytesRead = inputStream.read(buffer)) != -1) {
                                entryOutputStream.write(buffer, 0, bytesRead);
                            }
                        }
                    }
                }
                case "rar5" -> {
                    if (!entryDestination.exists()) {
                        try (OutputStream entryOutputStream = new FileOutputStream(entryDestination)) {
                            String normalizedTarget = normalizeName(fileName);
                            int itemIndex = -1;
                            for (int i = 0; i < seventhZipFile.getNumberOfItems(); i++) {
                                String path = (String) seventhZipFile.getProperty(i,
                                        net.sf.sevenzipjbinding.PropID.PATH);
                                if (normalizedTarget.equals(normalizeName(path))) {
                                    itemIndex = i;
                                    break;
                                }
                            }
                            if (itemIndex != -1) {
                                seventhZipFile.extractSlow(itemIndex,
                                        new net.sf.sevenzipjbinding.ISequentialOutStream() {
                                            @Override
                                            public int write(byte[] data)
                                                    throws net.sf.sevenzipjbinding.SevenZipException {
                                                try {
                                                    entryOutputStream.write(data);
                                                    return data.length;
                                                } catch (IOException e) {
                                                    throw new net.sf.sevenzipjbinding.SevenZipException(e);
                                                }
                                            }
                                        });
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("writeFile:" + fileName);
        }

    }

    public InputStream getInputStream(String fileName) {
        InputStream inputStream = null;
        try {
            if (this.getFileType().equals("zip")) {
                if (!this.zipFile.isEncrypted()) {
                    FileHeader header = findZipFileHeader(fileName);
                    if (header != null) {
                        inputStream = this.zipFile.getInputStream(header);
                    }
                } else {
                    inputStream = this.resourceLoader.getResource("classpath:/static/images/file_encrypted.png")
                            .getInputStream();
                }
            } else if (this.getFileType().equals("7z")) {
                SevenZArchiveEntry entry = this.getSevenZEntry(fileName);
                if (entry != null) {
                    inputStream = this.sevenZFile.getInputStream(entry);
                }
            } else if (this.getFileType().equals("rar")) {
                String normalizedTarget = normalizeName(fileName);
                var headerOpt = this.rarFile.getFileHeaders().stream()
                        .filter(entry -> normalizeName(entry.getFileName()).equals(normalizedTarget))
                        .findFirst();
                if (headerOpt.isPresent()) {
                    inputStream = this.rarFile.getInputStream(headerOpt.get());
                }
            } else if (this.getFileType().equals("rar5")) {
                // rar5는 extractSlow를 사용하여 파일로 직접 추출하는 방식이 이미 writeFile에 구현됨
                // getInputStream 호출 시 임시 파일이 필요할 수도 있으나, 현재 구조상 view에서 writeFile을 경유함
                System.out.println("rar5 getInputStream 호출됨 (미지원 - writeFile 사용 권장): " + fileName);
            }
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("getInputStream:" + fileName);
        }
        return inputStream;
    }

    public SevenZArchiveEntry getSevenZEntry(String fileName) throws IOException {
        String normalizedTarget = normalizeName(fileName);
        SevenZArchiveEntry entry;
        while ((entry = this.sevenZFile.getNextEntry()) != null) {
            if (!entry.isDirectory() && normalizeName(entry.getName()).equals(normalizedTarget)) {
                return entry;
            }
        }
        return null;
    }

    @Override
    public void close() throws Exception {
        if (zipFile != null) {
            zipFile.close();
        }
        if (sevenZFile != null) {
            sevenZFile.close();
        }
        if (rarFile != null) {
            rarFile.close();
        }
        if (seventhZipFile != null) {
            seventhZipFile.close();
        }
        if (rar5RandomAccessFile != null) {
            rar5RandomAccessFile.close();
        }
    }
}
