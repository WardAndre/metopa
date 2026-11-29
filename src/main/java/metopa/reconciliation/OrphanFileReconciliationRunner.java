package metopa.reconciliation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Profile("reconciliation")
class OrphanFileReconciliationRunner
        implements ApplicationRunner {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    OrphanFileReconciliationRunner.class
            );

    private final OrphanFileReconciliationService service;
    private final String mode;

    OrphanFileReconciliationRunner(
            OrphanFileReconciliationService service,
            @Value("${metopa.reconciliation.mode:dry-run}")
            String mode
    ) {
        this.service = service;
        this.mode = mode;
    }

    @Override
    public void run(ApplicationArguments args) {
        switch (mode) {
            case "dry-run" -> executeDryRun();

            case "delete" -> executeReconciliation();

            case null, default ->
                    throw new IllegalArgumentException(
                            "Invalid reconciliation mode: " + mode
                    );
        }
    }

    private void executeDryRun() {
        List<String> candidates =
                service.findCandidateKeys();

        LOGGER.info(
                "Dry-run completed. Candidates: {}",
                candidates.size()
        );

        for (String storageKey : candidates) {
            LOGGER.info(
                    "Candidate: {}",
                    storageKey
            );
        }
    }

    private void executeReconciliation() {
        List<String> processedKeys =
                service.reconcileOrphanFiles();

        LOGGER.info(
                "Reconciliation completed. Processed: {}",
                processedKeys.size()
        );

        for (String storageKey : processedKeys) {
            LOGGER.info(
                    "Processed: {}",
                    storageKey
            );
        }
    }
}
