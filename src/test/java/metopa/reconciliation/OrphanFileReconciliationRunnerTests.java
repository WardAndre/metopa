package metopa.reconciliation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith({
        MockitoExtension.class,
        OutputCaptureExtension.class
})
class OrphanFileReconciliationRunnerTests {

    @Mock
    private OrphanFileReconciliationService service;

    @Test
    void shouldIdentifyCandidatesInDryRunMode() {
        OrphanFileReconciliationRunner runner =
                new OrphanFileReconciliationRunner(
                        service,
                        "dry-run"
                );

        runner.run(
                new DefaultApplicationArguments()
        );

        verify(service)
                .findCandidateKeys();

        verify(service, never())
                .reconcileOrphanFiles();
    }

    @Test
    void shouldReconcileOrphanFilesInDeleteMode() {
        OrphanFileReconciliationRunner runner =
                new OrphanFileReconciliationRunner(
                        service,
                        "delete"
                );

        runner.run(
                new DefaultApplicationArguments()
        );

        verify(service)
                .reconcileOrphanFiles();

        verify(service, never())
                .findCandidateKeys();
    }

    @Test
    void shouldRejectInvalidReconciliationMode() {
        OrphanFileReconciliationRunner runner =
                new OrphanFileReconciliationRunner(
                        service,
                        "invalid"
                );

        assertThatThrownBy(() ->
                runner.run(
                        new DefaultApplicationArguments()
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        verifyNoInteractions(service);
    }

    @Test
    void shouldLogCandidateKeysInDryRunMode(
            CapturedOutput output
    ) {
        String coverKey =
                "covers/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        String pageKey =
                "installments/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        when(service.findCandidateKeys())
                .thenReturn(
                        List.of(coverKey, pageKey)
                );

        OrphanFileReconciliationRunner runner =
                new OrphanFileReconciliationRunner(
                        service,
                        "dry-run"
                );

        runner.run(
                new DefaultApplicationArguments()
        );

        assertThat(output.getAll())
                .contains(
                        "Dry-run completed. Candidates: 2",
                        coverKey,
                        pageKey
                );

        verify(service, never())
                .reconcileOrphanFiles();
    }

    @Test
    void shouldLogProcessedKeysInDeleteMode(
            CapturedOutput output
    ) {
        String coverKey =
                "covers/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        String pageKey =
                "installments/" + UUID.randomUUID()
                        + "/" + UUID.randomUUID();

        when(service.reconcileOrphanFiles())
                .thenReturn(
                        List.of(coverKey, pageKey)
                );

        OrphanFileReconciliationRunner runner =
                new OrphanFileReconciliationRunner(
                        service,
                        "delete"
                );

        runner.run(
                new DefaultApplicationArguments()
        );

        assertThat(output.getAll())
                .contains(
                        "Reconciliation completed. Processed: 2",
                        coverKey,
                        pageKey
                );

        verify(service, never())
                .findCandidateKeys();
    }

    @Test
    void shouldRejectNullReconciliationMode() {
        OrphanFileReconciliationRunner runner =
                new OrphanFileReconciliationRunner(
                        service,
                        null
                );

        assertThatThrownBy(() ->
                runner.run(
                        new DefaultApplicationArguments()
                )
        ).isInstanceOf(
                IllegalArgumentException.class
        );

        verifyNoInteractions(service);
    }

    @Test
    void shouldPropagateReconciliationFailure(
            CapturedOutput output
    ) {
        IllegalStateException failure =
                new IllegalStateException(
                        "Reconciliation failed."
                );

        when(service.reconcileOrphanFiles())
                .thenThrow(failure);

        OrphanFileReconciliationRunner runner =
                new OrphanFileReconciliationRunner(
                        service,
                        "delete"
                );

        assertThatThrownBy(() ->
                runner.run(
                        new DefaultApplicationArguments()
                )
        ).isSameAs(failure);

        assertThat(output.getAll())
                .doesNotContain(
                        "Reconciliation completed."
                );

        verify(service)
                .reconcileOrphanFiles();

        verify(service, never())
                .findCandidateKeys();
    }
}
