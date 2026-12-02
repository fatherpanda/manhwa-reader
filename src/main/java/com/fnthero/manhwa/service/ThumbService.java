package com.fnthero.manhwa.service;

import net.coobird.thumbnailator.Thumbnails;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

@Service
public class ThumbService {
    public void createThumbnail(String sourceImagePath, String destinationPath, int width, int height) throws IOException {
        File sourceImage = new File(sourceImagePath);
        Thumbnails.of(sourceImage)
                .size(width, height)
                .toFile(destinationPath);
    }

    public void createThumbnail(InputStream sourceStream, OutputStream outputStream, int width, int height) throws IOException {
        Thumbnails.of(sourceStream)
                .height(height)
                .outputFormat("png")
                .toOutputStream(outputStream);
    }
}
