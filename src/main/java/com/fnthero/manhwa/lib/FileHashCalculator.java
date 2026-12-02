package com.fnthero.manhwa.lib;

import java.io.FileInputStream;
import java.security.MessageDigest;

public class FileHashCalculator {
    String MD5 = "";

    public FileHashCalculator(String filePath) {

        int bufferSize = 1024 * 1024; // 1MB 버퍼 사이즈로 설정
        try (FileInputStream fis = new FileInputStream(filePath)) {
            MessageDigest md = MessageDigest.getInstance("MD5");

            byte[] buffer = new byte[bufferSize];
            int bytesRead;

            // 파일의 처음 일부분만 읽고 싶을 때 -> break
            // 파일의 처음 일부분만 읽어서 해시 값을 계산
            while ((bytesRead = fis.read(buffer)) != -1) {
                md.update(buffer, 0, bytesRead);

                // 예를 들어 파일의 처음 1MB만 읽고 싶을 때 break 사용
                if (fis.getChannel().position() >= 1024 * 1024) {
                    break;
                }
            }

            byte[] mdBytes = md.digest();

            StringBuilder sb = new StringBuilder();
            for (byte mdByte : mdBytes) {
                sb.append(Integer.toString((mdByte & 0xff) + 0x100, 16).substring(1));
            }
            MD5 = sb.toString();
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    public String getMD5() {
        return MD5;
    }
}
