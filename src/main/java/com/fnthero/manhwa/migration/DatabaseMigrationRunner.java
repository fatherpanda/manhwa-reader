package com.fnthero.manhwa.migration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DatabaseMigrationRunner implements ApplicationRunner {

    private final DatabaseMigrationService migrationService;

    @Override
    public void run(ApplicationArguments args) {
        boolean dryRun = args.containsOption("migration.dry-run") || "true".equalsIgnoreCase(System.getProperty("migration.dry-run"));
        boolean apply = args.containsOption("migration.apply") || "true".equalsIgnoreCase(System.getProperty("migration.apply"));
        String autoProp = System.getProperty("migration.auto", System.getenv("MANHWA_AUTO_MIGRATE"));
        boolean autoMigrate = autoProp == null || !"false".equalsIgnoreCase(autoProp);

        if (dryRun) {
            log.info("========== [MIGRATION DRY-RUN 모드 시작] ==========");
            MigrationReport report = migrationService.analyze();
            log.info(report.toSummaryString());
            log.info("========== [MIGRATION DRY-RUN 모드 종료] ==========");
        } else if (apply) {
            log.info("========== [MIGRATION APPLY (실제 적용) 모드 시작] ==========");
            MigrationReport report = migrationService.migrate(true);
            log.info(report.toSummaryString());
            log.info("========== [MIGRATION APPLY (실제 적용) 모드 종료] ==========");
        } else if (autoMigrate) {
            // 부팅 시 자동 감지 모드: 빈 bookcode나 중복 태그가 존재할 때만 자동 마이그레이션 실행
            MigrationReport report = migrationService.analyze();
            if (report.getEmptyBookCodeCount() > 0 ||
                    report.getDuplicateTagTotalRedundantCount() > 0 ||
                    report.getDuplicateBookCodeGroupCount() > 0 ||
                    report.getOrphanedReadCount() > 0) {
                log.info("DB 정비가 필요한 항목이 감지되었습니다 (빈 bookcode: {}건, 중복 태그: {}건, 중복 bookcode: {}건). 자동 마이그레이션을 시작합니다...",
                        report.getEmptyBookCodeCount(), report.getDuplicateTagTotalRedundantCount(), report.getDuplicateBookCodeGroupCount());
                MigrationReport appliedReport = migrationService.migrate(true);
                log.info("자동 마이그레이션이 완료되었습니다: \n{}", appliedReport.toSummaryString());
            } else {
                log.info("데이터베이스 상태가 정상입니다 (빈 bookcode: 0건, 중복 태그: 0건). 별도 마이그레이션을 건너뜁니다.");
            }
        }
    }
}
