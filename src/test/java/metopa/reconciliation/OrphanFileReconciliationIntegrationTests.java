package metopa.reconciliation;

import metopa.catalog.CatalogService;
import metopa.catalog.CreateWorkCommand;
import metopa.catalog.PresentationMode;
import metopa.catalog.ReadingDirection;
import metopa.catalog.WorkType;
import metopa.media.BinaryStorage;
import metopa.media.StorageOperationGuard;
import metopa.publication.CreateInstallmentCommand;
import metopa.publication.CreatePageCommand;
import metopa.publication.InstallmentType;
import metopa.publication.PublicationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        properties = {
                "metopa.storage.root=target/test-orphan-reconciliation-storage"
        }
)
class OrphanFileReconciliationIntegrationTests {

    private static final Path STORAGE_ROOT =
            Path.of("target/test-orphan-reconciliation-storage");

    @Autowired
    private CatalogService catalogService;

    @Autowired
    private PublicationService publicationService;

    @Autowired
    private BinaryStorage binaryStorage;

    @Autowired
    private OrphanFileReconciliationService reconciliationService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private StorageOperationGuard storageOperationGuard;

    @BeforeEach
    void setUp() throws IOException {
        clearStorage();
    }

    @Test
    void shouldIdentifyOrphanFileWithoutDeletingStoredContent() {
        UUID ownerId = UUID.randomUUID();

        UUID workId =
                catalogService.createWork(
                        new CreateWorkCommand(
                                ownerId,
                                "Orphan Reconciliation Work " + UUID.randomUUID(),
                                null,
                                WorkType.COMIC,
                                ReadingDirection.LEFT_TO_RIGHT,
                                PresentationMode.SINGLE_PAGE
                        )
                );

        byte[] coverContent =
                "referenced-cover".getBytes(StandardCharsets.UTF_8);

        catalogService.setCover(
                ownerId,
                workId,
                "image/webp",
                coverContent
        );

        String coverKey =
                jdbcTemplate.queryForObject(
                        """
                        SELECT cover_storage_key
                        FROM work
                        WHERE id = ?
                        """,
                        String.class,
                        workId
                );

        UUID installmentId =
                publicationService.createInstallment(
                        ownerId,
                        new CreateInstallmentCommand(
                                workId,
                                InstallmentType.ISSUE,
                                1,
                                null
                        )
                );

        byte[] pageContent =
                "referenced-page".getBytes(StandardCharsets.UTF_8);

        publicationService.createPage(
                ownerId,
                new CreatePageCommand(
                        installmentId,
                        1,
                        "image/jpeg",
                        pageContent
                )
        );

        String pageKey =
                jdbcTemplate.queryForObject(
                        """
                        SELECT storage_key
                        FROM installment_page
                        WHERE installment_id = ?
                          AND page_number = ?
                        """,
                        String.class,
                        installmentId,
                        1
                );

        byte[] orphanContent =
                "orphan-cover".getBytes(StandardCharsets.UTF_8);

        String orphanKey =
                binaryStorage.store(
                        "covers",
                        UUID.randomUUID(),
                        orphanContent
                );

        assertThat(binaryStorage.listKeys())
                .containsExactlyInAnyOrder(
                        coverKey,
                        pageKey,
                        orphanKey
                );

        assertThat(reconciliationService.findCandidateKeys())
                .containsExactly(orphanKey);

        assertThat(binaryStorage.read(coverKey))
                .isEqualTo(coverContent);

        assertThat(binaryStorage.read(pageKey))
                .isEqualTo(pageContent);

        assertThat(binaryStorage.read(orphanKey))
                .isEqualTo(orphanContent);
    }

    @Test
    void shouldTemporarilyIdentifyUncommittedCoverAsCandidate()
            throws Exception {

        UUID ownerId = UUID.randomUUID();

        UUID workId =
                catalogService.createWork(
                        new CreateWorkCommand(
                                ownerId,
                                "Concurrent Reconciliation Work",
                                null,
                                WorkType.COMIC,
                                ReadingDirection.LEFT_TO_RIGHT,
                                PresentationMode.SINGLE_PAGE
                        )
                );

        byte[] content =
                "concurrent-cover".getBytes(StandardCharsets.UTF_8);

        CountDownLatch fileStored =
                new CountDownLatch(1);

        CountDownLatch allowCommit =
                new CountDownLatch(1);

        ExecutorService executor =
                Executors.newSingleThreadExecutor();

        // Transaction A stores a new cover but waits before committing.
        Future<?> uploadTask =
                executor.submit(() ->
                        new TransactionTemplate(transactionManager)
                                .executeWithoutResult(status -> {

                                    catalogService.setCover(
                                            ownerId,
                                            workId,
                                            "image/webp",
                                            content
                                    );

                                    fileStored.countDown();

                                    try {
                                        if (!allowCommit.await(
                                                15,
                                                TimeUnit.SECONDS
                                        )) {
                                            throw new IllegalStateException(
                                                    "Timed out waiting for cover commit"
                                            );
                                        }
                                    } catch (InterruptedException exception) {
                                        Thread.currentThread().interrupt();

                                        throw new IllegalStateException(
                                                "Interrupted while waiting for commit",
                                                exception
                                        );
                                    }
                                })
                );

        String coverKey;

        try {
            // Wait until the physical file exists.
            assertThat(
                    fileStored.await(10, TimeUnit.SECONDS)
            ).isTrue();

            List<String> coverKeys =
                    binaryStorage.listKeys()
                            .stream()
                            .filter(key ->
                                    key.startsWith(
                                            "covers/" + workId + "/"
                                    )
                            )
                            .toList();

            assertThat(coverKeys)
                    .hasSize(1);

            coverKey = coverKeys.get(0);

            // Transaction B cannot see the uncommitted reference.
            String persistedKey =
                    jdbcTemplate.queryForObject(
                            """
                            SELECT cover_storage_key
                            FROM work
                            WHERE id = ?
                            """,
                            String.class,
                            workId
                    );

            assertThat(persistedKey)
                    .isNull();

            // The dry-run temporarily reports a false positive.
            assertThat(reconciliationService.findCandidateKeys())
                    .contains(coverKey);

            // Dry-run must never delete the file.
            assertThat(binaryStorage.read(coverKey))
                    .isEqualTo(content);

        } finally {
            // Always release Transaction A, even if an assertion fails.
            allowCommit.countDown();

            try {
                uploadTask.get(20, TimeUnit.SECONDS);
            } finally {
                executor.shutdownNow();
            }
        }

        // Transaction A has now committed.
        String committedKey =
                jdbcTemplate.queryForObject(
                        """
                        SELECT cover_storage_key
                        FROM work
                        WHERE id = ?
                        """,
                        String.class,
                        workId
                );

        assertThat(committedKey)
                .isEqualTo(coverKey);

        // The committed cover is no longer an orphan candidate.
        assertThat(reconciliationService.findCandidateKeys())
                .doesNotContain(coverKey);

        // Its physical content remains intact.
        assertThat(binaryStorage.read(coverKey))
                .isEqualTo(content);
    }

    @Test
    void shouldBlockCoverUploadWhileReconciliationHoldsExclusiveLock()
            throws Exception {

        UUID ownerId = UUID.randomUUID();

        UUID workId =
                catalogService.createWork(
                        new CreateWorkCommand(
                                ownerId,
                                "Guarded Cover Upload",
                                null,
                                WorkType.COMIC,
                                ReadingDirection.LEFT_TO_RIGHT,
                                PresentationMode.SINGLE_PAGE
                        )
                );

        CountDownLatch reconciliationLocked =
                new CountDownLatch(1);

        CountDownLatch releaseReconciliation =
                new CountDownLatch(1);

        CountDownLatch uploadStarted =
                new CountDownLatch(1);

        CountDownLatch uploadCompleted =
                new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        Future<?> reconciliationTask = null;
        Future<?> uploadTask = null;

        try {
            reconciliationTask = executor.submit(() ->
                    new TransactionTemplate(transactionManager)
                            .executeWithoutResult(status -> {

                                storageOperationGuard
                                        .lockForReconciliation();

                                reconciliationLocked.countDown();

                                try {
                                    if (!releaseReconciliation.await(
                                            20,
                                            TimeUnit.SECONDS
                                    )) {
                                        throw new IllegalStateException(
                                                "Timed out waiting to release reconciliation."
                                        );
                                    }
                                } catch (InterruptedException exception) {
                                    Thread.currentThread().interrupt();

                                    throw new IllegalStateException(
                                            "Reconciliation interrupted.",
                                            exception
                                    );
                                }
                            })
            );

            assertThat(
                    reconciliationLocked.await(
                            10,
                            TimeUnit.SECONDS
                    )
            ).isTrue();

            uploadTask = executor.submit(() -> {
                uploadStarted.countDown();

                catalogService.setCover(
                        ownerId,
                        workId,
                        "image/webp",
                        "guarded-cover-content".getBytes(
                                StandardCharsets.UTF_8
                        )
                );

                uploadCompleted.countDown();
            });

            assertThat(
                    uploadStarted.await(
                            10,
                            TimeUnit.SECONDS
                    )
            ).isTrue();

            // The real upload must wait for the exclusive lock.
            assertThat(
                    uploadCompleted.await(
                            1,
                            TimeUnit.SECONDS
                    )
            ).isFalse();

            // No cover should have been stored yet.
            assertThat(binaryStorage.listKeys())
                    .noneMatch(key ->
                            key.startsWith(
                                    "covers/" + workId + "/"
                            )
                    );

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

        String persistedKey =
                jdbcTemplate.queryForObject(
                        """
                        SELECT cover_storage_key
                        FROM work
                        WHERE id = ?
                        """,
                        String.class,
                        workId
                );

        assertThat(persistedKey)
                .isNotBlank();

        assertThat(binaryStorage.listKeys())
                .contains(persistedKey);

        assertThat(binaryStorage.read(persistedKey))
                .isEqualTo(
                        "guarded-cover-content".getBytes(
                                StandardCharsets.UTF_8
                        )
                );
    }

    @Test
    void shouldBlockPageUploadWhileReconciliationHoldsExclusiveLock()
            throws Exception {

        UUID ownerId = UUID.randomUUID();

        UUID workId =
                catalogService.createWork(
                        new CreateWorkCommand(
                                ownerId,
                                "Guarded Page Upload",
                                null,
                                WorkType.COMIC,
                                ReadingDirection.LEFT_TO_RIGHT,
                                PresentationMode.SINGLE_PAGE
                        )
                );

        UUID installmentId =
                publicationService.createInstallment(
                        ownerId,
                        new CreateInstallmentCommand(
                                workId,
                                InstallmentType.ISSUE,
                                1,
                                null
                        )
                );

        byte[] content =
                "guarded-page-content".getBytes(
                        StandardCharsets.UTF_8
                );

        CountDownLatch reconciliationLocked =
                new CountDownLatch(1);

        CountDownLatch releaseReconciliation =
                new CountDownLatch(1);

        CountDownLatch uploadStarted =
                new CountDownLatch(1);

        CountDownLatch uploadCompleted =
                new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        Future<?> reconciliationTask = null;
        Future<?> uploadTask = null;

        try {
            reconciliationTask = executor.submit(() ->
                    new TransactionTemplate(transactionManager)
                            .executeWithoutResult(status -> {

                                storageOperationGuard
                                        .lockForReconciliation();

                                reconciliationLocked.countDown();

                                try {
                                    if (!releaseReconciliation.await(
                                            20,
                                            TimeUnit.SECONDS
                                    )) {
                                        throw new IllegalStateException(
                                                "Timed out waiting to release reconciliation."
                                        );
                                    }
                                } catch (InterruptedException exception) {
                                    Thread.currentThread().interrupt();

                                    throw new IllegalStateException(
                                            "Reconciliation interrupted.",
                                            exception
                                    );
                                }
                            })
            );

            assertThat(
                    reconciliationLocked.await(
                            10,
                            TimeUnit.SECONDS
                    )
            ).isTrue();

            uploadTask = executor.submit(() -> {
                uploadStarted.countDown();

                publicationService.createPage(
                        ownerId,
                        new CreatePageCommand(
                                installmentId,
                                1,
                                "image/jpeg",
                                content
                        )
                );

                uploadCompleted.countDown();
            });

            assertThat(
                    uploadStarted.await(
                            10,
                            TimeUnit.SECONDS
                    )
            ).isTrue();

            // Page upload must wait for the exclusive lock.
            assertThat(
                    uploadCompleted.await(
                            1,
                            TimeUnit.SECONDS
                    )
            ).isFalse();

            // No page file should exist before lock release.
            assertThat(binaryStorage.listKeys())
                    .noneMatch(key ->
                            key.startsWith(
                                    "installments/"
                                            + installmentId
                                            + "/"
                            )
                    );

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

        String persistedKey =
                jdbcTemplate.queryForObject(
                        """
                        SELECT storage_key
                        FROM installment_page
                        WHERE installment_id = ?
                          AND page_number = ?
                        """,
                        String.class,
                        installmentId,
                        1
                );

        assertThat(persistedKey)
                .isNotBlank();

        assertThat(binaryStorage.listKeys())
                .contains(persistedKey);

        assertThat(binaryStorage.read(persistedKey))
                .isEqualTo(content);
    }

    @Test
    void shouldDeleteOnlyOrphanFilesAndPreserveReferencedContent() {
        UUID ownerId = UUID.randomUUID();

        UUID workId =
                catalogService.createWork(
                        new CreateWorkCommand(
                                ownerId,
                                "Orphan Cleanup Work",
                                null,
                                WorkType.COMIC,
                                ReadingDirection.LEFT_TO_RIGHT,
                                PresentationMode.SINGLE_PAGE
                        )
                );

        byte[] coverContent =
                "referenced-cover".getBytes(
                        StandardCharsets.UTF_8
                );

        catalogService.setCover(
                ownerId,
                workId,
                "image/webp",
                coverContent
        );

        String coverKey =
                jdbcTemplate.queryForObject(
                        """
                        SELECT cover_storage_key
                        FROM work
                        WHERE id = ?
                        """,
                        String.class,
                        workId
                );

        UUID installmentId =
                publicationService.createInstallment(
                        ownerId,
                        new CreateInstallmentCommand(
                                workId,
                                InstallmentType.ISSUE,
                                1,
                                null
                        )
                );

        byte[] pageContent =
                "referenced-page".getBytes(
                        StandardCharsets.UTF_8
                );

        publicationService.createPage(
                ownerId,
                new CreatePageCommand(
                        installmentId,
                        1,
                        "image/jpeg",
                        pageContent
                )
        );

        String pageKey =
                jdbcTemplate.queryForObject(
                        """
                        SELECT storage_key
                        FROM installment_page
                        WHERE installment_id = ?
                          AND page_number = ?
                        """,
                        String.class,
                        installmentId,
                        1
                );

        String orphanCoverKey =
                binaryStorage.store(
                        "covers",
                        workId,
                        "orphan-cover".getBytes(
                                StandardCharsets.UTF_8
                        )
                );

        String orphanPageKey =
                binaryStorage.store(
                        "installments",
                        installmentId,
                        "orphan-page".getBytes(
                                StandardCharsets.UTF_8
                        )
                );

        // All four files exist before reconciliation.
        assertThat(binaryStorage.listKeys())
                .containsExactlyInAnyOrder(
                        coverKey,
                        pageKey,
                        orphanCoverKey,
                        orphanPageKey
                );

        List<String> reconciledKeys =
                reconciliationService.reconcileOrphanFiles();

        // Only unreferenced files should be reconciled.
        assertThat(reconciledKeys)
                .containsExactlyInAnyOrder(
                        orphanCoverKey,
                        orphanPageKey
                );

        // Orphan files must no longer exist.
        assertThat(STORAGE_ROOT.resolve(orphanCoverKey))
                .doesNotExist();

        assertThat(STORAGE_ROOT.resolve(orphanPageKey))
                .doesNotExist();

        // Referenced files must remain intact.
        assertThat(binaryStorage.listKeys())
                .containsExactlyInAnyOrder(
                        coverKey,
                        pageKey
                );

        assertThat(binaryStorage.read(coverKey))
                .isEqualTo(coverContent);

        assertThat(binaryStorage.read(pageKey))
                .isEqualTo(pageContent);

        // Reconciliation must be idempotent.
        assertThat(reconciliationService.reconcileOrphanFiles())
                .isEmpty();
    }

    @Test
    void shouldPreserveConcurrentCoverUploadDuringReconciliation()
            throws Exception {

        UUID ownerId = UUID.randomUUID();

        UUID workId =
                catalogService.createWork(
                        new CreateWorkCommand(
                                ownerId,
                                "Concurrent Orphan Cleanup Work",
                                null,
                                WorkType.COMIC,
                                ReadingDirection.LEFT_TO_RIGHT,
                                PresentationMode.SINGLE_PAGE
                        )
                );

        byte[] coverContent =
                "concurrent-valid-cover".getBytes(
                        StandardCharsets.UTF_8
                );

        String orphanKey =
                binaryStorage.store(
                        "covers",
                        UUID.randomUUID(),
                        "actual-orphan".getBytes(
                                StandardCharsets.UTF_8
                        )
                );

        CountDownLatch fileStored =
                new CountDownLatch(1);

        CountDownLatch allowUploadCommit =
                new CountDownLatch(1);

        CountDownLatch reconciliationStarted =
                new CountDownLatch(1);

        CountDownLatch reconciliationCompleted =
                new CountDownLatch(1);

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        Future<?> uploadTask = null;

        Future<List<String>> reconciliationTask = null;

        String coverKey;

        try {
            // Transaction A stores a cover without committing.
            uploadTask = executor.submit(() ->
                    new TransactionTemplate(transactionManager)
                            .executeWithoutResult(status -> {

                                catalogService.setCover(
                                        ownerId,
                                        workId,
                                        "image/webp",
                                        coverContent
                                );

                                fileStored.countDown();

                                try {
                                    if (!allowUploadCommit.await(
                                            30,
                                            TimeUnit.SECONDS
                                    )) {
                                        throw new IllegalStateException(
                                                "Timed out waiting for upload commit."
                                        );
                                    }
                                } catch (InterruptedException exception) {
                                    Thread.currentThread().interrupt();

                                    throw new IllegalStateException(
                                            "Upload transaction interrupted.",
                                            exception
                                    );
                                }
                            })
            );

            assertThat(
                    fileStored.await(
                            10,
                            TimeUnit.SECONDS
                    )
            ).isTrue();

            List<String> coverKeys =
                    binaryStorage.listKeys()
                            .stream()
                            .filter(key ->
                                    key.startsWith(
                                            "covers/" + workId + "/"
                                    )
                            )
                            .toList();

            assertThat(coverKeys)
                    .hasSize(1);

            coverKey = coverKeys.get(0);

            // The dry-run still sees the uncommitted cover
            // as a candidate.
            assertThat(reconciliationService.findCandidateKeys())
                    .containsExactlyInAnyOrder(
                            coverKey,
                            orphanKey
                    );

            // Transaction B attempts actual reconciliation.
            reconciliationTask = executor.submit(() -> {

                reconciliationStarted.countDown();

                List<String> reconciledKeys =
                        reconciliationService.reconcileOrphanFiles();

                reconciliationCompleted.countDown();

                return reconciledKeys;
            });

            assertThat(
                    reconciliationStarted.await(
                            10,
                            TimeUnit.SECONDS
                    )
            ).isTrue();

            // Reconciliation must wait for the upload.
            assertThat(
                    reconciliationCompleted.await(
                            1,
                            TimeUnit.SECONDS
                    )
            ).isFalse();

            // Neither file should have been deleted yet.
            assertThat(STORAGE_ROOT.resolve(coverKey))
                    .exists();

            assertThat(STORAGE_ROOT.resolve(orphanKey))
                    .exists();

        } finally {
            allowUploadCommit.countDown();

            try {
                if (uploadTask != null) {
                    uploadTask.get(
                            20,
                            TimeUnit.SECONDS
                    );
                }

                if (reconciliationTask != null) {
                    reconciliationTask.get(
                            20,
                            TimeUnit.SECONDS
                    );
                }
            } finally {
                executor.shutdownNow();
            }
        }

        List<String> reconciledKeys =
                reconciliationTask.get(
                        10,
                        TimeUnit.SECONDS
                );

        // Only the actual orphan should have been deleted.
        assertThat(reconciledKeys)
                .containsExactly(orphanKey);

        assertThat(STORAGE_ROOT.resolve(orphanKey))
                .doesNotExist();

        // The concurrent cover must remain referenced.
        String persistedKey =
                jdbcTemplate.queryForObject(
                        """
                        SELECT cover_storage_key
                        FROM work
                        WHERE id = ?
                        """,
                        String.class,
                        workId
                );

        assertThat(persistedKey)
                .isEqualTo(coverKey);

        // Its physical content must remain intact.
        assertThat(binaryStorage.read(coverKey))
                .isEqualTo(coverContent);

        assertThat(binaryStorage.listKeys())
                .containsExactly(coverKey);

        // A subsequent reconciliation has nothing to delete.
        assertThat(reconciliationService.reconcileOrphanFiles())
                .isEmpty();
    }

    @Test
    void shouldPreserveFilesBelongingToRestrictedWork() {
        UUID ownerId = UUID.randomUUID();

        UUID workId =
                catalogService.createWork(
                        new CreateWorkCommand(
                                ownerId,
                                "Restricted Reconciliation Work",
                                null,
                                WorkType.COMIC,
                                ReadingDirection.LEFT_TO_RIGHT,
                                PresentationMode.SINGLE_PAGE
                        )
                );

        byte[] coverContent =
                "restricted-work-cover".getBytes(
                        StandardCharsets.UTF_8
                );

        catalogService.setCover(
                ownerId,
                workId,
                "image/webp",
                coverContent
        );

        String coverKey =
                jdbcTemplate.queryForObject(
                        """
                        SELECT cover_storage_key
                        FROM work
                        WHERE id = ?
                        """,
                        String.class,
                        workId
                );

        UUID installmentId =
                publicationService.createInstallment(
                        ownerId,
                        new CreateInstallmentCommand(
                                workId,
                                InstallmentType.ISSUE,
                                1,
                                null
                        )
                );

        byte[] pageContent =
                "restricted-work-page".getBytes(
                        StandardCharsets.UTF_8
                );

        publicationService.createPage(
                ownerId,
                new CreatePageCommand(
                        installmentId,
                        1,
                        "image/jpeg",
                        pageContent
                )
        );

        String pageKey =
                jdbcTemplate.queryForObject(
                        """
                        SELECT storage_key
                        FROM installment_page
                        WHERE installment_id = ?
                          AND page_number = ?
                        """,
                        String.class,
                        installmentId,
                        1
                );

        // Restrict the work without removing its file references.
        int updatedRows =
                jdbcTemplate.update(
                        """
                        UPDATE work
                        SET visibility = 'RESTRICTED'
                        WHERE id = ?
                        """,
                        workId
                );

        assertThat(updatedRows)
                .isEqualTo(1);

        String visibility =
                jdbcTemplate.queryForObject(
                        """
                        SELECT visibility
                        FROM work
                        WHERE id = ?
                        """,
                        String.class,
                        workId
                );

        assertThat(visibility)
                .isEqualTo("RESTRICTED");

        String orphanKey =
                binaryStorage.store(
                        "covers",
                        workId,
                        "actual-orphan".getBytes(
                                StandardCharsets.UTF_8
                        )
                );

        // Only the unreferenced file is a candidate.
        assertThat(reconciliationService.findCandidateKeys())
                .containsExactly(orphanKey);

        List<String> reconciledKeys =
                reconciliationService.reconcileOrphanFiles();

        assertThat(reconciledKeys)
                .containsExactly(orphanKey);

        assertThat(STORAGE_ROOT.resolve(orphanKey))
                .doesNotExist();

        // Restricted work files must remain intact.
        assertThat(binaryStorage.read(coverKey))
                .isEqualTo(coverContent);

        assertThat(binaryStorage.read(pageKey))
                .isEqualTo(pageContent);

        assertThat(binaryStorage.listKeys())
                .containsExactlyInAnyOrder(
                        coverKey,
                        pageKey
                );

        assertThat(reconciliationService.reconcileOrphanFiles())
                .isEmpty();
    }

    @Test
    void shouldRejectReconciliationInsideExistingTransaction() {
        byte[] content =
                "orphan-content".getBytes(
                        StandardCharsets.UTF_8
                );

        String orphanKey =
                binaryStorage.store(
                        "covers",
                        UUID.randomUUID(),
                        content
                );

        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        transaction.executeWithoutResult(status -> {

            assertThatThrownBy(() ->
                    reconciliationService.reconcileOrphanFiles()
            )
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage(
                            "Orphan file reconciliation must run "
                                    + "outside an existing transaction."
                    );

            // Rejected reconciliation must not delete files.
            assertThat(binaryStorage.read(orphanKey))
                    .isEqualTo(content);
        });

        // The file must remain intact after the transaction.
        assertThat(binaryStorage.listKeys())
                .containsExactly(orphanKey);

        assertThat(binaryStorage.read(orphanKey))
                .isEqualTo(content);

        // Reconciliation is allowed outside the transaction.
        assertThat(reconciliationService.reconcileOrphanFiles())
                .containsExactly(orphanKey);

        assertThat(STORAGE_ROOT.resolve(orphanKey))
                .doesNotExist();
    }

    private void clearStorage() throws IOException {
        if (Files.notExists(STORAGE_ROOT)) {
            return;
        }

        try (Stream<Path> paths = Files.walk(STORAGE_ROOT)) {
            for (Path path : paths
                    .sorted(Comparator.reverseOrder())
                    .toList()) {
                Files.delete(path);
            }
        }
    }
}
