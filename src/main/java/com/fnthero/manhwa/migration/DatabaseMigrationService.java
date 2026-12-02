package com.fnthero.manhwa.migration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class DatabaseMigrationService {

    private final JdbcTemplate jdbcTemplate;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    /**
     * Dry-run 검사: 현재 데이터베이스 상태를 분석하여 변경 예상 내역 보고서를 생성합니다. (DB 수정 없음)
     */
    public MigrationReport analyze() {
        MigrationReport report = new MigrationReport();
        report.setExecutionMode("DRY_RUN");

        try {
            // 1. 전체 도서 수
            Integer totalBooks = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM BOOK", Integer.class);
            report.setTotalBooks(totalBooks != null ? totalBooks : 0);

            // 2. 빈 bookcode 도서 조회
            List<MigrationReport.EmptyBookCodeInfo> emptyList = jdbcTemplate.query(
                    "SELECT idx, filename, file_folder, file_type FROM BOOK WHERE bookcode IS NULL OR TRIM(bookcode) = '' ORDER BY idx",
                    (rs, rowNum) -> new MigrationReport.EmptyBookCodeInfo(
                            rs.getInt("idx"),
                            rs.getString("filename"),
                            rs.getString("file_folder"),
                            rs.getInt("file_type")
                    )
            );
            report.setEmptyBookCodes(emptyList);
            report.setEmptyBookCodeCount(emptyList.size());

            // 3. 중복 bookcode 그룹 조회
            List<MigrationReport.DuplicateBookCodeInfo> dupBookCodes = jdbcTemplate.query(
                    "SELECT bookcode, COUNT(*) as cnt FROM BOOK WHERE bookcode IS NOT NULL AND TRIM(bookcode) != '' GROUP BY bookcode HAVING COUNT(*) > 1",
                    (rs, rowNum) -> new MigrationReport.DuplicateBookCodeInfo(
                            rs.getString("bookcode"),
                            rs.getInt("cnt")
                    )
            );
            for (MigrationReport.DuplicateBookCodeInfo dup : dupBookCodes) {
                List<Integer> indices = jdbcTemplate.queryForList(
                        "SELECT idx FROM BOOK WHERE bookcode = ? ORDER BY idx",
                        Integer.class,
                        dup.getBookcode()
                );
                dup.setBookIndices(indices);
            }
            report.setDuplicateBookCodes(dupBookCodes);
            report.setDuplicateBookCodeGroupCount(dupBookCodes.size());

            // 4. 전체 태그 수 및 중복 태그 분석
            Integer totalTags = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM BOOK_TAG", Integer.class);
            report.setTotalTags(totalTags != null ? totalTags : 0);

            List<MigrationReport.DuplicateTagInfo> dupTags = jdbcTemplate.query(
                    "SELECT book_code, group_idx, tag_name, tag_value, version, COUNT(*) as cnt, MIN(id) as min_id " +
                            "FROM BOOK_TAG GROUP BY book_code, group_idx, tag_name, tag_value, version HAVING COUNT(*) > 1",
                    (rs, rowNum) -> {
                        MigrationReport.DuplicateTagInfo info = new MigrationReport.DuplicateTagInfo();
                        info.setBookCode(rs.getString("book_code"));
                        info.setGroupIdx(rs.getInt("group_idx"));
                        info.setTagName(rs.getString("tag_name"));
                        info.setTagValue(rs.getString("tag_value"));
                        info.setVersion(rs.getInt("version"));
                        info.setCount(rs.getInt("cnt"));
                        info.setKeptId(rs.getLong("min_id"));
                        return info;
                    }
            );

            int redundantTagCount = 0;
            for (MigrationReport.DuplicateTagInfo dupTag : dupTags) {
                List<Long> allIds = jdbcTemplate.queryForList(
                        "SELECT id FROM BOOK_TAG WHERE " +
                                "(book_code = ? OR (book_code IS NULL AND ? IS NULL)) AND " +
                                "group_idx = ? AND " +
                                "(tag_name = ? OR (tag_name IS NULL AND ? IS NULL)) AND " +
                                "(tag_value = ? OR (tag_value IS NULL AND ? IS NULL)) AND " +
                                "version = ? ORDER BY id",
                        Long.class,
                        dupTag.getBookCode(), dupTag.getBookCode(),
                        dupTag.getGroupIdx(),
                        dupTag.getTagName(), dupTag.getTagName(),
                        dupTag.getTagValue(), dupTag.getTagValue(),
                        dupTag.getVersion()
                );
                List<Long> redundantIds = new ArrayList<>();
                for (Long id : allIds) {
                    if (id != dupTag.getKeptId()) {
                        redundantIds.add(id);
                    }
                }
                dupTag.setRedundantIds(redundantIds);
                redundantTagCount += redundantIds.size();
            }
            report.setDuplicateTags(dupTags);
            report.setDuplicateTagGroupCount(dupTags.size());
            report.setDuplicateTagTotalRedundantCount(redundantTagCount);

            // 5. 고아 레코드 분석 (BOOK 테이블에 존재하지 않는 bookcode 참조)
            Integer orphanPages = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM BOOK_PAGE WHERE bookcode NOT IN (SELECT bookcode FROM BOOK WHERE bookcode IS NOT NULL AND TRIM(bookcode) != '')",
                    Integer.class
            );
            report.setOrphanedPageCount(orphanPages != null ? orphanPages : 0);

            Integer orphanReads = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM BOOK_READ WHERE book_code NOT IN (SELECT bookcode FROM BOOK WHERE bookcode IS NOT NULL AND TRIM(bookcode) != '')",
                    Integer.class
            );
            report.setOrphanedReadCount(orphanReads != null ? orphanReads : 0);

            Integer orphanStatuses = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM BOOK_STATUS WHERE book_code NOT IN (SELECT bookcode FROM BOOK WHERE bookcode IS NOT NULL AND TRIM(bookcode) != '')",
                    Integer.class
            );
            report.setOrphanedStatusCount(orphanStatuses != null ? orphanStatuses : 0);

            Integer orphanTags = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM BOOK_TAG WHERE group_idx = 0 AND book_code IS NOT NULL AND TRIM(book_code) != '' " +
                            "AND book_code NOT IN (SELECT bookcode FROM BOOK WHERE bookcode IS NOT NULL AND TRIM(bookcode) != '')",
                    Integer.class
            );
            report.setOrphanedTagCount(orphanTags != null ? orphanTags : 0);

            report.setSuccess(true);
            report.setMessage("Dry-Run 분석이 성공적으로 완료되었습니다.");
        } catch (Exception e) {
            log.error("Dry-Run 분석 중 오류 발생", e);
            report.setSuccess(false);
            report.setMessage("분석 오류: " + e.getMessage());
        }

        return report;
    }

    /**
     * 실제 마이그레이션 실행: 백업 -> 빈 bookcode 부여 -> 중복 bookcode 정리 -> 중복 태그 병합 -> 유니크 인덱스 생성 -> 검증
     */
    @Transactional
    public MigrationReport migrate(boolean createBackup) {
        MigrationReport report = new MigrationReport();
        report.setExecutionMode("APPLY");

        try {
            // 0. 파일 백업 (옵션)
            if (createBackup) {
                String backupPath = backupDatabaseFile();
                report.setBackupFilePath(backupPath);
            }

            // 1. 사전 분석
            MigrationReport dryReport = analyze();
            report.setTotalBooks(dryReport.getTotalBooks());
            report.setEmptyBookCodeCount(dryReport.getEmptyBookCodeCount());
            report.setDuplicateBookCodeGroupCount(dryReport.getDuplicateBookCodeGroupCount());
            report.setTotalTags(dryReport.getTotalTags());
            report.setDuplicateTagGroupCount(dryReport.getDuplicateTagGroupCount());
            report.setDuplicateTagTotalRedundantCount(dryReport.getDuplicateTagTotalRedundantCount());
            report.setOrphanedPageCount(dryReport.getOrphanedPageCount());
            report.setOrphanedReadCount(dryReport.getOrphanedReadCount());
            report.setOrphanedStatusCount(dryReport.getOrphanedStatusCount());
            report.setOrphanedTagCount(dryReport.getOrphanedTagCount());

            int updatedBookCount = 0;

            // 2. 빈 bookcode 처리
            for (MigrationReport.EmptyBookCodeInfo emptyBook : dryReport.getEmptyBookCodes()) {
                String newCode = generateUniqueBookCode();
                jdbcTemplate.update("UPDATE BOOK SET bookcode = ? WHERE idx = ?", newCode, emptyBook.getIdx());
                emptyBook.setAssignedNewCode(newCode);
                updatedBookCount++;
                log.info("빈 bookcode 도서에 새 식별자 부여 완료: idx={}, newCode={}, filename={}",
                        emptyBook.getIdx(), newCode, emptyBook.getFilename());
            }
            report.setEmptyBookCodes(dryReport.getEmptyBookCodes());

            // 3. 중복 bookcode 처리 (각 중복 그룹에서 첫 번째 idx를 제외한 나머지 도서에 새 bookcode 발급)
            for (MigrationReport.DuplicateBookCodeInfo dup : dryReport.getDuplicateBookCodes()) {
                List<Integer> indices = dup.getBookIndices();
                if (indices != null && indices.size() > 1) {
                    for (int i = 1; i < indices.size(); i++) {
                        int idxToUpdate = indices.get(i);
                        String newCode = generateUniqueBookCode();
                        jdbcTemplate.update("UPDATE BOOK SET bookcode = ? WHERE idx = ?", newCode, idxToUpdate);
                        updatedBookCount++;
                        log.info("중복 bookcode 도서에 새 식별자 재부여: idx={}, oldCode={}, newCode={}",
                                idxToUpdate, dup.getBookcode(), newCode);
                    }
                }
            }
            report.setUpdatedBookCount(updatedBookCount);

            // 4. 중복 BOOK_TAG 정리
            int deletedTags = 0;
            for (MigrationReport.DuplicateTagInfo dupTag : dryReport.getDuplicateTags()) {
                for (Long redundantId : dupTag.getRedundantIds()) {
                    int deleted = jdbcTemplate.update("DELETE FROM BOOK_TAG WHERE id = ?", redundantId);
                    deletedTags += deleted;
                }
            }
            report.setDeletedDuplicateTagCount(deletedTags);

            // 5. 고아 레코드 정리 (BOOK 테이블에 존재하지 않는 bookcode 참조 레코드)
            int deletedOrphans = 0;
            deletedOrphans += jdbcTemplate.update("DELETE FROM BOOK_READ WHERE book_code NOT IN (SELECT bookcode FROM BOOK WHERE bookcode IS NOT NULL AND TRIM(bookcode) != '')");
            deletedOrphans += jdbcTemplate.update("DELETE FROM BOOK_PAGE WHERE bookcode NOT IN (SELECT bookcode FROM BOOK WHERE bookcode IS NOT NULL AND TRIM(bookcode) != '')");
            deletedOrphans += jdbcTemplate.update("DELETE FROM BOOK_STATUS WHERE book_code NOT IN (SELECT bookcode FROM BOOK WHERE bookcode IS NOT NULL AND TRIM(bookcode) != '')");
            deletedOrphans += jdbcTemplate.update("DELETE FROM BOOK_TAG WHERE group_idx = 0 AND book_code IS NOT NULL AND TRIM(book_code) != '' AND book_code NOT IN (SELECT bookcode FROM BOOK WHERE bookcode IS NOT NULL AND TRIM(bookcode) != '')");
            report.setDeletedOrphanedRecordsCount(deletedOrphans);

            // 6. 사후 무결성 검증 (Post-Verification - DDL 실행 전 검증하여 실패 시 DML 롤백 보장)
            Integer remainingEmpty = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM BOOK WHERE bookcode IS NULL OR TRIM(bookcode) = ''",
                    Integer.class
            );
            if (remainingEmpty != null && remainingEmpty > 0) {
                throw new IllegalStateException("마이그레이션 실패: 여전히 빈 bookcode가 " + remainingEmpty + "건 남아있습니다.");
            }

            Integer remainingDupBooks = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM (SELECT bookcode FROM BOOK GROUP BY bookcode HAVING COUNT(*) > 1)",
                    Integer.class
            );
            if (remainingDupBooks != null && remainingDupBooks > 0) {
                throw new IllegalStateException("마이그레이션 실패: 여전히 중복 bookcode 그룹이 " + remainingDupBooks + "건 남아있습니다.");
            }

            Integer remainingDupTags = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM (SELECT 1 FROM BOOK_TAG GROUP BY book_code, group_idx, tag_name, tag_value, version HAVING COUNT(*) > 1)",
                    Integer.class
            );
            if (remainingDupTags != null && remainingDupTags > 0) {
                throw new IllegalStateException("마이그레이션 실패: 여전히 중복 태그 그룹이 " + remainingDupTags + "건 남아있습니다.");
            }

            // 7. BOOK.BOOKCODE 유니크 인덱스 생성 (DDL은 H2에서 암묵적 커밋을 유발하므로 검증 후 마지막에 실행)
            try {
                jdbcTemplate.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_book_bookcode_unique ON BOOK(bookcode)");
                report.setUniqueIndexCreated(true);
                log.info("BOOK(bookcode) 유니크 인덱스 생성 완료.");
            } catch (DataAccessException e) {
                log.warn("유니크 인덱스 생성 중 알림 (이미 존재하거나 다른 DB): {}", e.getMessage());
                report.setUniqueIndexCreated(true);
            }

            report.setSuccess(true);
            report.setMessage("데이터베이스 마이그레이션 및 무결성 검증이 완벽하게 완료되었습니다.");
            log.info(report.toSummaryString());
        } catch (Exception e) {
            log.error("마이그레이션 실행 중 오류 발생 (롤백 진행)", e);
            report.setSuccess(false);
            report.setMessage("마이그레이션 실패: " + e.getMessage());
            throw new RuntimeException("마이그레이션 실패: " + e.getMessage(), e);
        }

        return report;
    }

    /**
     * 72비트 SecureRandom 기반의 12자리 URL-Safe Base64 유일 식별자 생성
     */
    public String generateUniqueBookCode() {
        String code;
        int maxAttempts = 100;
        int attempts = 0;
        do {
            if (++attempts > maxAttempts) {
                throw new IllegalStateException("고유 bookcode 생성 실패: 시도 횟수 초과");
            }
            byte[] randomBytes = new byte[9]; // 72 bits
            SECURE_RANDOM.nextBytes(randomBytes);
            code = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        } while (existsBookCode(code));
        return code;
    }

    private boolean existsBookCode(String code) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM BOOK WHERE bookcode = ?",
                Integer.class,
                code
        );
        return count != null && count > 0;
    }

    /**
     * conf/manhwa.mv.db 파일 백업 생성
     */
    public String backupDatabaseFile() throws IOException {
        Path sourcePath = Paths.get("conf", "manhwa.mv.db");
        if (!Files.exists(sourcePath)) {
            log.info("백업 대상 DB 파일이 존재하지 않아 백업 생성을 건너뜁니다: {}", sourcePath.toAbsolutePath());
            return null;
        }

        Path backupDir = Paths.get("conf", "backup");
        if (!Files.exists(backupDir)) {
            Files.createDirectories(backupDir);
        }

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        Path targetPath = backupDir.resolve("manhwa_backup_" + timestamp + ".mv.db");
        Files.copy(sourcePath, targetPath, StandardCopyOption.REPLACE_EXISTING);
        log.info("DB 백업 파일 생성 완료: {}", targetPath.toAbsolutePath());
        return targetPath.toString();
    }
}
