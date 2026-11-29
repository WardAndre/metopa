package metopa.reconciliation;

import metopa.catalog.CatalogService;
import metopa.media.BinaryStorage;
import metopa.media.StorageOperationGuard;
import metopa.publication.PublicationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.HashSet;
import java.util.Set;

@Service
public class OrphanFileReconciliationService {

    private final BinaryStorage binaryStorage;
    private final CatalogService catalogService;
    private final PublicationService publicationService;
    private final StorageOperationGuard storageOperationGuard;
    private final PlatformTransactionManager transactionManager;

    public OrphanFileReconciliationService(
            BinaryStorage binaryStorage,
            CatalogService catalogService,
            PublicationService publicationService,
            StorageOperationGuard storageOperationGuard,
            PlatformTransactionManager transactionManager
    ) {
        this.binaryStorage = binaryStorage;
        this.catalogService = catalogService;
        this.publicationService = publicationService;
        this.storageOperationGuard = storageOperationGuard;
        this.transactionManager = transactionManager;
    }

    public List<String> findCandidateKeys() {
        List<String> storedKeys =
                binaryStorage.listKeys();

        Set<String> referencedKeys =
                new HashSet<>(
                        catalogService.findReferencedCoverStorageKeys()
                );

        referencedKeys.addAll(
                publicationService.findReferencedPageStorageKeys()
        );

        return storedKeys.stream()
                .filter(key -> !referencedKeys.contains(key))
                .toList();
    }

    public List<String> reconcileOrphanFiles() {
        if (TransactionSynchronizationManager
                .isActualTransactionActive()) {
            throw new IllegalStateException(
                    "Orphan file reconciliation must run "
                            + "outside an existing transaction."
            );
        }

        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        transaction.setIsolationLevel(
                TransactionDefinition.ISOLATION_READ_COMMITTED
        );

        return transaction.execute(status -> {
            storageOperationGuard.lockForReconciliation();

            List<String> candidateKeys =
                    findCandidateKeys();

            for (String storageKey : candidateKeys) {
                binaryStorage.delete(storageKey);
            }

            return candidateKeys;
        });
    }
}
