package com.fnthero.manhwa.migration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(locations = "classpath:application-test.properties")
class DatabaseMigrationServiceTest {

    @Autowired
    private DatabaseMigrationService migrationService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        // 기존 데이터 및 인덱스 정리
        try {
            jdbcTemplate.execute("DROP INDEX IF EXISTS idx_book_bookcode_unique");
        } catch (Exception ignored) {
        }
        jdbcTemplate.execute("DELETE FROM BOOK_TAG");
        jdbcTemplate.execute("DELETE FROM BOOK_PAGE");
        jdbcTemplate.execute("DELETE FROM BOOK_READ");
        jdbcTemplate.execute("DELETE FROM BOOK_STATUS");
        jdbcTemplate.execute("DELETE FROM BOOK");

        // 더미 데이터 세팅
        // 1. 정상 도서 2건
        jdbcTemplate.update("INSERT INTO BOOK (idx, bookcode, filename, file_folder, file_type, filesize, last_modify_date, total_page, main_page, seq, is_grouped, version, tag_gen, view, lib_idx, group_idx) " +
                "VALUES (1, 'normalcode01', 'normal1.zip', '/folder1', 0, 1024, 0, 10, 0, 0, false, 0, 0, 0, 1, 0)");
        jdbcTemplate.update("INSERT INTO BOOK (idx, bookcode, filename, file_folder, file_type, filesize, last_modify_date, total_page, main_page, seq, is_grouped, version, tag_gen, view, lib_idx, group_idx) " +
                "VALUES (2, 'normalcode02', 'normal2.zip', '/folder1', 0, 2048, 0, 20, 0, 0, false, 0, 0, 0, 1, 0)");

        // 2. 빈 bookcode 도서 2건 (폴더 타입 등)
        jdbcTemplate.update("INSERT INTO BOOK (idx, bookcode, filename, file_folder, file_type, filesize, last_modify_date, total_page, main_page, seq, is_grouped, version, tag_gen, view, lib_idx, group_idx) " +
                "VALUES (3, '', 'empty_folder_1', '/folder1', 1, 0, 0, 0, 0, 0, false, 0, 0, 0, 1, 0)");
        jdbcTemplate.update("INSERT INTO BOOK (idx, bookcode, filename, file_folder, file_type, filesize, last_modify_date, total_page, main_page, seq, is_grouped, version, tag_gen, view, lib_idx, group_idx) " +
                "VALUES (4, null, 'empty_folder_2', '/folder1', 1, 0, 0, 0, 0, 0, false, 0, 0, 0, 1, 0)");

        // 3. 중복 bookcode 도서 2건 (동일 bookcode = 'duplicate_code')
        jdbcTemplate.update("INSERT INTO BOOK (idx, bookcode, filename, file_folder, file_type, filesize, last_modify_date, total_page, main_page, seq, is_grouped, version, tag_gen, view, lib_idx, group_idx) " +
                "VALUES (5, 'dup_code_01', 'dup1.zip', '/folder1', 0, 1024, 0, 15, 0, 0, false, 0, 0, 0, 1, 0)");
        jdbcTemplate.update("INSERT INTO BOOK (idx, bookcode, filename, file_folder, file_type, filesize, last_modify_date, total_page, main_page, seq, is_grouped, version, tag_gen, view, lib_idx, group_idx) " +
                "VALUES (6, 'dup_code_01', 'dup2.zip', '/folder1', 0, 1024, 0, 15, 0, 0, false, 0, 0, 0, 1, 0)");

        // 4. 태그 데이터 세팅: 1개 정상 태그, 2개 중복 태그 그룹 (총 5개 레코드)
        jdbcTemplate.update("INSERT INTO BOOK_TAG (id, book_code, group_idx, tag_name, tag_value, seq, version) " +
                "VALUES (101, 'normalcode01', 0, '작가', '홍길동', 0, 0)");

        // 중복 그룹 1 (id 102, 103)
        jdbcTemplate.update("INSERT INTO BOOK_TAG (id, book_code, group_idx, tag_name, tag_value, seq, version) " +
                "VALUES (102, 'normalcode02', 0, '장르', '액션', 0, 0)");
        jdbcTemplate.update("INSERT INTO BOOK_TAG (id, book_code, group_idx, tag_name, tag_value, seq, version) " +
                "VALUES (103, 'normalcode02', 0, '장르', '액션', 0, 0)");

        // 중복 그룹 2 (id 104, 105)
        jdbcTemplate.update("INSERT INTO BOOK_TAG (id, book_code, group_idx, tag_name, tag_value, seq, version) " +
                "VALUES (104, 'normalcode02', 0, '연도', '2024', 0, 0)");
        jdbcTemplate.update("INSERT INTO BOOK_TAG (id, book_code, group_idx, tag_name, tag_value, seq, version) " +
                "VALUES (105, 'normalcode02', 0, '연도', '2024', 0, 0)");
    }

    @Test
    @DisplayName("Dry-run 분석 검증: 데이터 변경 없이 빈 코드, 중복 코드, 중복 태그를 정확히 탐지해야 한다")
    void testAnalyzeDryRun() {
        MigrationReport report = migrationService.analyze();

        assertThat(report.isSuccess()).isTrue();
        assertThat(report.getExecutionMode()).isEqualTo("DRY_RUN");
        assertThat(report.getTotalBooks()).isEqualTo(6);
        assertThat(report.getEmptyBookCodeCount()).isEqualTo(2);
        assertThat(report.getDuplicateBookCodeGroupCount()).isEqualTo(1);
        assertThat(report.getTotalTags()).isEqualTo(5);
        assertThat(report.getDuplicateTagGroupCount()).isEqualTo(2);
        assertThat(report.getDuplicateTagTotalRedundantCount()).isEqualTo(2);

        // Dry-run은 DB를 변경하지 않아야 함
        Integer emptyCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM BOOK WHERE bookcode IS NULL OR TRIM(bookcode) = ''", Integer.class);
        assertThat(emptyCount).isEqualTo(2);
    }

    @Test
    @DisplayName("마이그레이션 실행 검증: 빈 코드 발급, 중복 코드 해결, 중복 태그 삭제, 유니크 인덱스 생성이 완벽히 수행되어야 한다")
    void testMigrateExecution() {
        MigrationReport report = migrationService.migrate(false);

        assertThat(report.isSuccess()).isTrue();
        assertThat(report.getExecutionMode()).isEqualTo("APPLY");
        assertThat(report.getUpdatedBookCount()).isEqualTo(3); // 빈 코드 2건 + 중복 코드 1건
        assertThat(report.getDeletedDuplicateTagCount()).isEqualTo(2);
        assertThat(report.isUniqueIndexCreated()).isTrue();

        // 1. 빈 bookcode가 0건인지 확인
        Integer emptyCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM BOOK WHERE bookcode IS NULL OR TRIM(bookcode) = ''", Integer.class);
        assertThat(emptyCount).isEqualTo(0);

        // 2. 중복 bookcode가 0건인지 확인
        Integer dupBookCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM (SELECT bookcode FROM BOOK GROUP BY bookcode HAVING COUNT(*) > 1)", Integer.class);
        assertThat(dupBookCount).isEqualTo(0);

        // 3. 새로 발급된 bookcode는 12자리 URL-safe Base64여야 함
        String code3 = jdbcTemplate.queryForObject("SELECT bookcode FROM BOOK WHERE idx = 3", String.class);
        String code4 = jdbcTemplate.queryForObject("SELECT bookcode FROM BOOK WHERE idx = 4", String.class);
        String code6 = jdbcTemplate.queryForObject("SELECT bookcode FROM BOOK WHERE idx = 6", String.class);

        assertThat(code3).isNotNull().hasSize(12);
        assertThat(code4).isNotNull().hasSize(12);
        assertThat(code6).isNotNull().hasSize(12).isNotEqualTo("dup_code_01");

        // 4. 중복 태그가 정리되어 고유 태그만 3개 남아있어야 함 (id 101, 102, 104)
        Integer remainingTags = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM BOOK_TAG", Integer.class);
        assertThat(remainingTags).isEqualTo(3);

        Integer remainingDupTags = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM (SELECT 1 FROM BOOK_TAG GROUP BY book_code, group_idx, tag_name, tag_value, version HAVING COUNT(*) > 1)",
                Integer.class);
        assertThat(remainingDupTags).isEqualTo(0);
    }

    @Test
    @DisplayName("멱등성 검증: 마이그레이션을 2회 연속 실행해도 오류 없이 0건 변경으로 완료되어야 한다")
    void testIdempotency() {
        // 1회 실행
        migrationService.migrate(false);

        // 2회 실행
        MigrationReport report2 = migrationService.migrate(false);
        assertThat(report2.isSuccess()).isTrue();
        assertThat(report2.getUpdatedBookCount()).isEqualTo(0);
        assertThat(report2.getDeletedDuplicateTagCount()).isEqualTo(0);
    }
}
