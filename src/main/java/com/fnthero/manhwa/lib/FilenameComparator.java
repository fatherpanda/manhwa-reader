package com.fnthero.manhwa.lib;

import com.fnthero.manhwa.dto.CompressFileInfo;
import net.lingala.zip4j.model.FileHeader;

import java.util.Comparator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FilenameComparator implements Comparator<CompressFileInfo> {
    @Override
    public int compare(CompressFileInfo o1, CompressFileInfo o2) {
        String s1 = java.text.Normalizer.normalize(o1.getFileName(), java.text.Normalizer.Form.NFC);
        String s2 = java.text.Normalizer.normalize(o2.getFileName(), java.text.Normalizer.Form.NFC);

        // 디렉토리인 경우 먼저 처리
        if (o1.isDirectory() && !o2.isDirectory())
            return -1;
        if (!o1.isDirectory() && o2.isDirectory())
            return 1;
        if (o1.isDirectory()) {
            return s1.compareTo(s2);
        }

        // 파일명에서 숫자 부분을 추출하여 비교
        Pattern pattern = Pattern.compile("\\d+");
        Matcher m1 = pattern.matcher(s1);
        Matcher m2 = pattern.matcher(s2);

        int pos1 = 0;
        int pos2 = 0;

        while (m1.find() && m2.find()) {
            // 숫자 앞의 문자열 비교
            String prefix1 = s1.substring(pos1, m1.start());
            String prefix2 = s2.substring(pos2, m2.start());
            int prefixCompare = prefix1.compareTo(prefix2);
            if (prefixCompare != 0)
                return prefixCompare;

            // 숫자 비교 (Long.parseLong 사용)
            try {
                long num1 = Long.parseLong(m1.group());
                long num2 = Long.parseLong(m2.group());
                if (num1 != num2) {
                    return Long.compare(num1, num2);
                }
            } catch (NumberFormatException e) {
                // Long.parseLong 실패 시 문자열로 비교 (혹시라도 너무 큰 숫자가 있는 경우)
                int numCompare = m1.group().compareTo(m2.group());
                if (numCompare != 0) {
                    return numCompare;
                }
            }

            pos1 = m1.end();
            pos2 = m2.end();
        }

        // 남은 문자열 비교
        return s1.substring(pos1).compareTo(s2.substring(pos2));
    }
}
