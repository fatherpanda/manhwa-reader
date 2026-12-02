package com.fnthero.manhwa.lib;

import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;

import java.io.IOException;
import java.io.InputStream;

public class SevenZExtend extends InputStream {
    private final SevenZFile sevenZFile;
    private final long size;
    private long remaining;

    public SevenZExtend(SevenZFile sevenZFile, SevenZArchiveEntry entry) {
        this.sevenZFile = sevenZFile;
        this.size = entry.getSize();
        this.remaining = size;
    }
    @Override
    public int read() throws IOException {
        byte[] b = new byte[1];
        int read = read(b, 0, 1);
        return (read == -1) ? -1 : (b[0] & 0xFF);
    }

    @Override
    public int read(byte[] b, int off, int len) throws IOException {
        if (remaining <= 0) return -1;
        int bytesToRead = (int) Math.min(len, remaining);
        int bytesRead = sevenZFile.read(b, off, bytesToRead);
        if (bytesRead > 0) remaining -= bytesRead;
        return bytesRead;
    }
}
