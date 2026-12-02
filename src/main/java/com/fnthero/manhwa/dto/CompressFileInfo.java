package com.fnthero.manhwa.dto;

import lombok.Data;

@Data
public class CompressFileInfo {
    private String fileName;
    private String filePath;
    private long fileSize;
    private String fileMime;
    private long lastModifyDate;
    private boolean isDirectory;
    private long uncompressedSize;
    // Getter and Setter methods
}
