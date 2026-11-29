package metopa.media;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
public class StorageOperationGuard {

    // Dedicated advisory-lock namespace for Metopa storage.
    private static final int LOCK_NAMESPACE = 0x4D45544F;

    private static final int STORAGE_LOCK_ID = 1;

    private final JdbcTemplate jdbcTemplate;

    public StorageOperationGuard(
            JdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void lockForUpload() {
        jdbcTemplate.execute(
                "SELECT pg_advisory_xact_lock_shared("
                        + LOCK_NAMESPACE
                        + ", "
                        + STORAGE_LOCK_ID
                        + ")"
        );
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void lockForReconciliation() {
        jdbcTemplate.execute(
                "SELECT pg_advisory_xact_lock("
                        + LOCK_NAMESPACE
                        + ", "
                        + STORAGE_LOCK_ID
                        + ")"
        );
    }
}
