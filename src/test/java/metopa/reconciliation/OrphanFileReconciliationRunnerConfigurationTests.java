package metopa.reconciliation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class OrphanFileReconciliationRunnerConfigurationTests {

    @Mock
    private OrphanFileReconciliationService service;

    private ApplicationContextRunner contextRunner() {
        return new ApplicationContextRunner()
                .withBean(
                        OrphanFileReconciliationService.class,
                        () -> service
                )
                .withUserConfiguration(
                        OrphanFileReconciliationRunner.class
                );
    }

    @Test
    void shouldNotRegisterRunnerWithoutReconciliationProfile() {
        contextRunner()
                .run(context -> {
                    assertThat(context)
                            .hasNotFailed()
                            .doesNotHaveBean(
                                    OrphanFileReconciliationRunner.class
                            );

                    verifyNoInteractions(service);
                });
    }

    @Test
    void shouldNotRegisterRunnerWhenDeleteModeIsConfiguredWithoutProfile() {
        contextRunner()
                .withPropertyValues(
                        "metopa.reconciliation.mode=delete"
                )
                .run(context -> {
                    assertThat(context)
                            .hasNotFailed()
                            .doesNotHaveBean(
                                    OrphanFileReconciliationRunner.class
                            );

                    verifyNoInteractions(service);
                });
    }

    @Test
    void shouldDefaultToDryRunWhenReconciliationProfileIsActive() {
        contextRunner()
                .withInitializer(context ->
                        context.getEnvironment()
                                .setActiveProfiles("reconciliation")
                )
                .run(context -> {
                    assertThat(context)
                            .hasNotFailed()
                            .hasSingleBean(
                                    OrphanFileReconciliationRunner.class
                            );

                    OrphanFileReconciliationRunner runner =
                            context.getBean(
                                    OrphanFileReconciliationRunner.class
                            );

                    runner.run(
                            new DefaultApplicationArguments()
                    );

                    verify(service)
                            .findCandidateKeys();

                    verify(service, never())
                            .reconcileOrphanFiles();
                });
    }

    @Test
    void shouldExecuteDeleteModeWhenReconciliationProfileIsActive() {
        contextRunner()
                .withInitializer(context ->
                        context.getEnvironment()
                                .setActiveProfiles("reconciliation")
                )
                .withPropertyValues(
                        "metopa.reconciliation.mode=delete"
                )
                .run(context -> {
                    assertThat(context)
                            .hasNotFailed()
                            .hasSingleBean(
                                    OrphanFileReconciliationRunner.class
                            );

                    OrphanFileReconciliationRunner runner =
                            context.getBean(
                                    OrphanFileReconciliationRunner.class
                            );

                    runner.run(
                            new DefaultApplicationArguments()
                    );

                    verify(service)
                            .reconcileOrphanFiles();

                    verify(service, never())
                            .findCandidateKeys();
                });
    }
}
