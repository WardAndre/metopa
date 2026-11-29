
package metopa.reconciliation;

import metopa.catalog.CatalogService;
import metopa.media.BinaryStorage;
import metopa.media.BinaryStorageException;
import metopa.media.StorageOperationGuard;
import metopa.publication.PublicationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrphanFileReconciliationServiceTests {

    @Mock
    private BinaryStorage binaryStorage;

    @Mock
    private CatalogService catalogService;

    @Mock
    private PublicationService publicationService;

    @Mock
    private StorageOperationGuard storageOperationGuard;

    @Mock
    private PlatformTransactionManager transactionManager;

    @InjectMocks
    private OrphanFileReconciliationService service;

    @Test
    void shouldIdentifyOnlyUnreferencedFilesWithoutDeletingThem() {
        String coverKey =
                "covers/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        String pageKey =
                "installments/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        String orphanKey =
                "covers/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        when(binaryStorage.listKeys())
                .thenReturn(
                        List.of(coverKey, pageKey, orphanKey)
                );

        when(catalogService.findReferencedCoverStorageKeys())
                .thenReturn(List.of(coverKey));

        when(publicationService.findReferencedPageStorageKeys())
                .thenReturn(List.of(pageKey));

        List<String> candidates =
                service.findCandidateKeys();

        assertThat(candidates)
                .containsExactly(orphanKey);

        verify(binaryStorage, never())
                .delete(anyString());
    }

    @Test
    void shouldReturnNoCandidatesWhenAllFilesAreReferenced() {
        String coverKey =
                "covers/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        String pageKey =
                "installments/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        when(binaryStorage.listKeys())
                .thenReturn(List.of(coverKey, pageKey));

        when(catalogService.findReferencedCoverStorageKeys())
                .thenReturn(List.of(coverKey));

        when(publicationService.findReferencedPageStorageKeys())
                .thenReturn(List.of(pageKey));

        assertThat(service.findCandidateKeys())
                .isEmpty();

        verify(binaryStorage, never())
                .delete(anyString());
    }

    @Test
    void shouldReturnAllFilesWhenNoReferencesExist() {
        String firstKey =
                "covers/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        String secondKey =
                "installments/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        when(binaryStorage.listKeys())
                .thenReturn(List.of(firstKey, secondKey));

        when(catalogService.findReferencedCoverStorageKeys())
                .thenReturn(List.of());

        when(publicationService.findReferencedPageStorageKeys())
                .thenReturn(List.of());

        assertThat(service.findCandidateKeys())
                .containsExactly(firstKey, secondKey);

        verify(binaryStorage, never())
                .delete(anyString());
    }

    @Test
    void shouldReturnNoCandidatesWhenStorageIsEmpty() {
        String missingCoverKey =
                "covers/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        when(binaryStorage.listKeys())
                .thenReturn(List.of());

        when(catalogService.findReferencedCoverStorageKeys())
                .thenReturn(List.of(missingCoverKey));

        when(publicationService.findReferencedPageStorageKeys())
                .thenReturn(List.of());

        assertThat(service.findCandidateKeys())
                .isEmpty();

        verify(binaryStorage, never())
                .delete(anyString());
    }

    @Test
    void shouldNotDeleteFilesWhenCoverReferenceQueryFails() {
        String storedKey =
                "covers/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        SimpleTransactionStatus transactionStatus =
                new SimpleTransactionStatus();

        when(transactionManager.getTransaction(
                any(TransactionDefinition.class)
        )).thenReturn(transactionStatus);

        when(binaryStorage.listKeys())
                .thenReturn(List.of(storedKey));

        when(catalogService.findReferencedCoverStorageKeys())
                .thenThrow(
                        new DataAccessResourceFailureException(
                                "Failed to query cover references."
                        )
                );

        assertThatThrownBy(() ->
                service.reconcileOrphanFiles()
        )
                .isInstanceOf(
                        DataAccessResourceFailureException.class
                )
                .hasMessage(
                        "Failed to query cover references."
                );

        verify(storageOperationGuard)
                .lockForReconciliation();

        verify(binaryStorage, never())
                .delete(anyString());

        verifyNoInteractions(publicationService);

        verify(transactionManager)
                .rollback(transactionStatus);

        verify(transactionManager, never())
                .commit(transactionStatus);
    }

    @Test
    void shouldNotDeleteFilesWhenPageReferenceQueryFails() {
        String coverKey =
                "covers/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        String pageKey =
                "installments/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        SimpleTransactionStatus transactionStatus =
                new SimpleTransactionStatus();

        when(transactionManager.getTransaction(
                any(TransactionDefinition.class)
        )).thenReturn(transactionStatus);

        when(binaryStorage.listKeys())
                .thenReturn(List.of(coverKey, pageKey));

        when(catalogService.findReferencedCoverStorageKeys())
                .thenReturn(List.of(coverKey));

        when(publicationService.findReferencedPageStorageKeys())
                .thenThrow(
                        new DataAccessResourceFailureException(
                                "Failed to query page references."
                        )
                );

        assertThatThrownBy(() ->
                service.reconcileOrphanFiles()
        )
                .isInstanceOf(
                        DataAccessResourceFailureException.class
                )
                .hasMessage(
                        "Failed to query page references."
                );

        verify(storageOperationGuard)
                .lockForReconciliation();

        verify(binaryStorage, never())
                .delete(anyString());

        verify(transactionManager)
                .rollback(transactionStatus);

        verify(transactionManager, never())
                .commit(transactionStatus);
    }

    @Test
    void shouldNotDeleteFilesWhenStorageInventoryFails() {
        SimpleTransactionStatus transactionStatus =
                new SimpleTransactionStatus();

        when(transactionManager.getTransaction(
                any(TransactionDefinition.class)
        )).thenReturn(transactionStatus);

        when(binaryStorage.listKeys())
                .thenThrow(
                        new BinaryStorageException(
                                "Failed to list binary content.",
                                new IOException("Storage unavailable.")
                        )
                );

        assertThatThrownBy(() ->
                service.reconcileOrphanFiles()
        )
                .isInstanceOf(BinaryStorageException.class)
                .hasMessage("Failed to list binary content.")
                .hasCauseInstanceOf(IOException.class);

        verify(storageOperationGuard)
                .lockForReconciliation();

        verify(binaryStorage, never())
                .delete(anyString());

        verifyNoInteractions(
                catalogService,
                publicationService
        );

        verify(transactionManager)
                .rollback(transactionStatus);

        verify(transactionManager, never())
                .commit(transactionStatus);
    }

    @Test
    void shouldRecoverOnNextReconciliationAfterPartialDeletionFailure() {
        String firstKey =
                "covers/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        String secondKey =
                "covers/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        String thirdKey =
                "installments/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        SimpleTransactionStatus firstTransaction =
                new SimpleTransactionStatus();

        SimpleTransactionStatus secondTransaction =
                new SimpleTransactionStatus();

        when(transactionManager.getTransaction(
                any(TransactionDefinition.class)
        )).thenReturn(
                firstTransaction,
                secondTransaction
        );

        when(binaryStorage.listKeys())
                .thenReturn(List.of(firstKey, secondKey, thirdKey))
                .thenReturn(List.of(secondKey, thirdKey));

        when(catalogService.findReferencedCoverStorageKeys())
                .thenReturn(List.of());

        when(publicationService.findReferencedPageStorageKeys())
                .thenReturn(List.of());

        // The first file is deleted successfully.
        doNothing()
                .when(binaryStorage)
                .delete(firstKey);

        // The second file fails on the first attempt
        // and succeeds on the next reconciliation.
        doThrow(
                new BinaryStorageException(
                        "Failed to delete binary content.",
                        new IOException("Storage deletion failed.")
                )
        )
                .doNothing()
                .when(binaryStorage)
                .delete(secondKey);

        // The third file is deleted successfully
        // during the next reconciliation.
        doNothing()
                .when(binaryStorage)
                .delete(thirdKey);

        // First reconciliation fails after deleting the first file.
        assertThatThrownBy(() ->
                service.reconcileOrphanFiles()
        )
                .isInstanceOf(BinaryStorageException.class)
                .hasMessage("Failed to delete binary content.")
                .hasCauseInstanceOf(IOException.class);

        verify(binaryStorage)
                .delete(firstKey);

        verify(binaryStorage)
                .delete(secondKey);

        verify(binaryStorage, never())
                .delete(thirdKey);

        verify(transactionManager)
                .rollback(firstTransaction);

        verify(transactionManager, never())
                .commit(firstTransaction);

        // A new reconciliation processes the remaining files.
        List<String> reconciledKeys =
                service.reconcileOrphanFiles();

        assertThat(reconciledKeys)
                .containsExactly(secondKey, thirdKey);

        verify(binaryStorage, times(1))
                .delete(firstKey);

        verify(binaryStorage, times(2))
                .delete(secondKey);

        verify(binaryStorage, times(1))
                .delete(thirdKey);

        verify(binaryStorage, times(2))
                .listKeys();

        verify(catalogService, times(2))
                .findReferencedCoverStorageKeys();

        verify(publicationService, times(2))
                .findReferencedPageStorageKeys();

        verify(storageOperationGuard, times(2))
                .lockForReconciliation();

        verify(transactionManager)
                .commit(secondTransaction);

        verify(transactionManager, never())
                .rollback(secondTransaction);
    }
}
