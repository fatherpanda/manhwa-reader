package com.fnthero.manhwa.migration;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class MigrationReport {

    private String executionMode; // DRY_RUN, APPLY
    private boolean success;
    private String message;
    private String backupFilePath;

    private int totalBooks;
    private int emptyBookCodeCount;
    private List<EmptyBookCodeInfo> emptyBookCodes = new ArrayList<>();

    private int duplicateBookCodeGroupCount;
    private List<DuplicateBookCodeInfo> duplicateBookCodes = new ArrayList<>();

    private int totalTags;
    private int duplicateTagGroupCount;
    private int duplicateTagTotalRedundantCount;
    private List<DuplicateTagInfo> duplicateTags = new ArrayList<>();

    private int orphanedPageCount;
    private int orphanedReadCount;
    private int orphanedStatusCount;
    private int orphanedTagCount;

    private int updatedBookCount;
    private int deletedDuplicateTagCount;
    private int deletedOrphanedRecordsCount;
    private boolean uniqueIndexCreated;

    @Data
    public static class EmptyBookCodeInfo {
        private int idx;
        private String filename;
        private String fileFolder;
        private int fileType;
        private String assignedNewCode;

        public EmptyBookCodeInfo(int idx, String filename, String fileFolder, int fileType) {
            this.idx = idx;
            this.filename = filename;
            this.fileFolder = fileFolder;
            this.fileType = fileType;
        }
    }

    @Data
    public static class DuplicateBookCodeInfo {
        private String bookcode;
        private int count;
        private List<Integer> bookIndices = new ArrayList<>();

        public DuplicateBookCodeInfo(String bookcode, int count) {
            this.bookcode = bookcode;
            this.count = count;
        }
    }

    @Data
    public static class DuplicateTagInfo {
        private String bookCode;
        private int groupIdx;
        private String tagName;
        private String tagValue;
        private int version;
        private int count;
        private long keptId;
        private List<Long> redundantIds = new ArrayList<>();
    }

    public String toSummaryString() {
        StringBuilder sb = new StringBuilder();
        sb.append("\n=======================================================\n");
        sb.append(String.format("       데이터베이스 마이그레이션 보고서 [%s]\n", executionMode));
        sb.append("=======================================================\n");
        sb.append(String.format("- 실행 결과: %s (%s)\n", success ? "성공" : "실패", message != null ? message : ""));
        if (backupFilePath != null) {
            sb.append(String.format("- 백업 파일: %s\n", backupFilePath));
        }
        sb.append("-------------------------------------------------------\n");
        sb.append(String.format("- 총 도서(BOOK) 수: %d\n", totalBooks));
        sb.append(String.format("- 빈 bookcode 도서 수: %d 건\n", emptyBookCodeCount));
        sb.append(String.format("- 중복 bookcode 그룹 수: %d 건\n", duplicateBookCodeGroupCount));
        sb.append(String.format("- 총 태그(BOOK_TAG) 수: %d\n", totalTags));
        sb.append(String.format("- 중복 태그 그룹 수: %d 건 (제거 대상 중복 태그: %d 건)\n", duplicateTagGroupCount, duplicateTagTotalRedundantCount));
        sb.append("-------------------------------------------------------\n");
        sb.append(String.format("- 고아 BOOK_PAGE 레코드: %d 건\n", orphanedPageCount));
        sb.append(String.format("- 고아 BOOK_READ 레코드: %d 건\n", orphanedReadCount));
        sb.append(String.format("- 고아 BOOK_STATUS 레코드: %d 건\n", orphanedStatusCount));
        sb.append(String.format("- 고아 BOOK_TAG 레코드: %d 건\n", orphanedTagCount));
        sb.append("-------------------------------------------------------\n");
        if ("APPLY".equalsIgnoreCase(executionMode)) {
            sb.append(String.format("- 갱신된 도서(bookcode 발급/정리) 수: %d 건\n", updatedBookCount));
            sb.append(String.format("- 삭제된 중복 태그 수: %d 건\n", deletedDuplicateTagCount));
            sb.append(String.format("- 정리된 고아 레코드 수: %d 건\n", deletedOrphanedRecordsCount));
            sb.append(String.format("- BOOK(bookcode) 유니크 인덱스 생성: %s\n", uniqueIndexCreated ? "완료" : "미생성"));
        }
        sb.append("=======================================================\n");
        return sb.toString();
    }
}
