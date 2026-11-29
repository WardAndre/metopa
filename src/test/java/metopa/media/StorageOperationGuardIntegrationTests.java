package metopa.media;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class StorageOperationGuardIntegrationTests {

    @Autowired
    private StorageOperationGuard guard;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void shouldWaitForActiveUploadBeforeAcquiringReconciliationLock()
            throws Exception {

        CountDownLatch uploadLocked =
                new CountDownLatch(1);

        CountDownLatch releaseUpload =
                new CountDownLatch(1);

        CountDownLatch reconciliationStarted =
                new CountDownLatch(1);

        CountDownLatch reconciliationLocked =
                new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        Future<?> uploadTask = null;
        Future<?> reconciliationTask = null;

        try {
            uploadTask = executor.submit(() ->
                    new TransactionTemplate(transactionManager)
                            .executeWithoutResult(status -> {

                                guard.lockForUpload();
                                uploadLocked.countDown();

                                awaitLatch(releaseUpload);
                            })
            );

            assertThat(
                    uploadLocked.await(10, TimeUnit.SECONDS)
            ).isTrue();

            reconciliationTask = executor.submit(() ->
                    new TransactionTemplate(transactionManager)
                            .executeWithoutResult(status -> {

                                reconciliationStarted.countDown();

                                guard.lockForReconciliation();

                                reconciliationLocked.countDown();
                            })
            );

            assertThat(
                    reconciliationStarted.await(
                            10,
                            TimeUnit.SECONDS
                    )
            ).isTrue();

            // Reconciliation must wait for the upload transaction.
            assertThat(
                    reconciliationLocked.await(
                            1,
                            TimeUnit.SECONDS
                    )
            ).isFalse();

        } finally {
            releaseUpload.countDown();

            try {
                if (uploadTask != null) {
                    uploadTask.get(15, TimeUnit.SECONDS);
                }

                if (reconciliationTask != null) {
                    reconciliationTask.get(15, TimeUnit.SECONDS);
                }
            } finally {
                executor.shutdownNow();
            }
        }

        // Reconciliation can proceed after upload commits.
        assertThat(reconciliationLocked.getCount())
                .isZero();
    }

    @Test
    void shouldBlockUploadWhileReconciliationHoldsExclusiveLock()
            throws Exception {

        CountDownLatch reconciliationLocked =
                new CountDownLatch(1);

        CountDownLatch releaseReconciliation =
                new CountDownLatch(1);

        CountDownLatch uploadStarted =
                new CountDownLatch(1);

        CountDownLatch uploadLocked =
                new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        Future<?> reconciliationTask = null;
        Future<?> uploadTask = null;

        try {
            // Transaction A acquires the exclusive lock.
            reconciliationTask = executor.submit(() ->
                    new TransactionTemplate(transactionManager)
                            .executeWithoutResult(status -> {

                                guard.lockForReconciliation();

                                reconciliationLocked.countDown();

                                awaitLatch(releaseReconciliation);
                            })
            );

            assertThat(
                    reconciliationLocked.await(
                            10,
                            TimeUnit.SECONDS
                    )
            ).isTrue();

            // Transaction B attempts to acquire a shared lock.
            uploadTask = executor.submit(() ->
                    new TransactionTemplate(transactionManager)
                            .executeWithoutResult(status -> {

                                uploadStarted.countDown();

                                guard.lockForUpload();

                                uploadLocked.countDown();
                            })
            );

            assertThat(
                    uploadStarted.await(
                            10,
                            TimeUnit.SECONDS
                    )
            ).isTrue();

            // Upload must wait while reconciliation holds the lock.
            assertThat(
                    uploadLocked.await(
                            1,
                            TimeUnit.SECONDS
                    )
            ).isFalse();

        } finally {
            releaseReconciliation.countDown();

            try {
                if (reconciliationTask != null) {
                    reconciliationTask.get(
                            20,
                            TimeUnit.SECONDS
                    );
                }

                if (uploadTask != null) {
                    uploadTask.get(
                            20,
                            TimeUnit.SECONDS
                    );
                }
            } finally {
                executor.shutdownNow();
            }
        }

        // Upload proceeds after reconciliation commits.
        assertThat(uploadLocked.getCount())
                .isZero();
    }

    @Test
    void shouldAllowConcurrentUploadsToHoldSharedLocks()
            throws Exception {

        CountDownLatch firstUploadLocked =
                new CountDownLatch(1);

        CountDownLatch releaseFirstUpload =
                new CountDownLatch(1);

        CountDownLatch secondUploadLocked =
                new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        Future<?> firstUpload = null;
        Future<?> secondUpload = null;

        try {
            firstUpload = executor.submit(() ->
                    new TransactionTemplate(transactionManager)
                            .executeWithoutResult(status -> {

                                guard.lockForUpload();

                                firstUploadLocked.countDown();

                                awaitLatch(releaseFirstUpload);
                            })
            );

            assertThat(
                    firstUploadLocked.await(
                            10,
                            TimeUnit.SECONDS
                    )
            ).isTrue();

            secondUpload = executor.submit(() ->
                    new TransactionTemplate(transactionManager)
                            .executeWithoutResult(status -> {

                                guard.lockForUpload();

                                secondUploadLocked.countDown();
                            })
            );

            // Shared locks must be compatible.
            assertThat(
                    secondUploadLocked.await(
                            10,
                            TimeUnit.SECONDS
                    )
            ).isTrue();

            // The first transaction is still open.
            assertThat(releaseFirstUpload.getCount())
                    .isEqualTo(1);

        } finally {
            releaseFirstUpload.countDown();

            try {
                if (firstUpload != null) {
                    firstUpload.get(20, TimeUnit.SECONDS);
                }

                if (secondUpload != null) {
                    secondUpload.get(20, TimeUnit.SECONDS);
                }
            } finally {
                executor.shutdownNow();
            }
        }
    }

    private static void awaitLatch(
            CountDownLatch latch
    ) {
        try {
            if (!latch.await(15, TimeUnit.SECONDS)) {
                throw new IllegalStateException(
                        "Timed out waiting for transaction release."
                );
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Transaction interrupted.",
                    exception
            );
        }
    }
}
