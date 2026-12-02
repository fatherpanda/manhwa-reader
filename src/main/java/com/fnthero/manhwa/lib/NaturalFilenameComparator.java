package com.fnthero.manhwa.lib;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.Locale;

/**
 * Compares filenames in the order people normally expect: 1, 2, 10 instead of
 * 1, 10, 2.
 */
public final class NaturalFilenameComparator implements Comparator<String> {
    public static final NaturalFilenameComparator INSTANCE = new NaturalFilenameComparator();

    private NaturalFilenameComparator() {
    }

    @Override
    public int compare(String left, String right) {
        String normalizedLeft = normalize(left);
        String normalizedRight = normalize(right);
        int result = compareNormalized(normalizedLeft, normalizedRight);
        if (result != 0) {
            return result;
        }
        return Normalizer.normalize(left, Normalizer.Form.NFC)
                .compareTo(Normalizer.normalize(right, Normalizer.Form.NFC));
    }

    private String normalize(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFC)
                .toLowerCase(Locale.ROOT);
    }

    private int compareNormalized(String left, String right) {
        int leftIndex = 0;
        int rightIndex = 0;
        while (leftIndex < left.length() && rightIndex < right.length()) {
            char leftChar = left.charAt(leftIndex);
            char rightChar = right.charAt(rightIndex);

            if (Character.isDigit(leftChar) && Character.isDigit(rightChar)) {
                int leftEnd = digitEnd(left, leftIndex);
                int rightEnd = digitEnd(right, rightIndex);
                String leftNumber = stripLeadingZeros(left.substring(leftIndex, leftEnd));
                String rightNumber = stripLeadingZeros(right.substring(rightIndex, rightEnd));

                int lengthComparison = Integer.compare(leftNumber.length(), rightNumber.length());
                if (lengthComparison != 0) {
                    return lengthComparison;
                }
                int numberComparison = leftNumber.compareTo(rightNumber);
                if (numberComparison != 0) {
                    return numberComparison;
                }

                int zeroComparison = Integer.compare(leftEnd - leftIndex, rightEnd - rightIndex);
                if (zeroComparison != 0) {
                    return zeroComparison;
                }
                leftIndex = leftEnd;
                rightIndex = rightEnd;
                continue;
            }

            if (leftChar != rightChar) {
                return Character.compare(leftChar, rightChar);
            }
            leftIndex++;
            rightIndex++;
        }
        return Integer.compare(left.length(), right.length());
    }

    private int digitEnd(String value, int start) {
        int end = start;
        while (end < value.length() && Character.isDigit(value.charAt(end))) {
            end++;
        }
        return end;
    }

    private String stripLeadingZeros(String value) {
        int index = 0;
        while (index < value.length() - 1 && value.charAt(index) == '0') {
            index++;
        }
        return value.substring(index);
    }
}
