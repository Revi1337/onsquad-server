package revi1337.onsquad.infrastructure.aws.s3.cleanup;

import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class S3BatchDeletionScheduler {

    private final S3CleanupOrchestrator s3CleanupOrchestrator;

    @Scheduled(cron = "${onsquad.aws.s3.delete-batch-cron}")
    public void deleteInBatch() {
        LocalDateTime startAt = LocalDate.now().atStartOfDay();
        s3CleanupOrchestrator.execute(startAt);
    }
}
