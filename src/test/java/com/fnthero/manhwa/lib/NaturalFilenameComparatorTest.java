package com.fnthero.manhwa.lib;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NaturalFilenameComparatorTest {

    @Test
    void sortsVolumeNumbersNaturally() {
        List<String> filenames = new ArrayList<>(List.of(
                "작품 10권.zip",
                "작품 2권.zip",
                "작품 01권.zip",
                "작품 1권.zip"));

        filenames.sort(NaturalFilenameComparator.INSTANCE);

        assertThat(filenames).containsExactly(
                "작품 1권.zip",
                "작품 01권.zip",
                "작품 2권.zip",
                "작품 10권.zip");
    }
}
