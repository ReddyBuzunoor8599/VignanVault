package edu.vignan.vignanvault.storage;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class SupabaseProductionConfigValidatorTest {

    @Configuration
    @EnableConfigurationProperties(StorageProperties.class)
    static class TestConfig {}

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(TestConfig.class, SupabaseProductionConfigValidator.class);

    @Test
    void prodProfile_missingUrl_failsStartup() {
        contextRunner
                .withPropertyValues(
                        "spring.profiles.active=prod",
                        "vignanvault.supabase.url=",
                        "vignanvault.supabase.service-role-key=test-key",
                        "vignanvault.supabase.bucket=vignanvault-resources"
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(IllegalStateException.class);
                });
    }

    @Test
    void prodProfile_missingServiceRoleKey_failsStartup() {
        contextRunner
                .withPropertyValues(
                        "spring.profiles.active=prod",
                        "vignanvault.supabase.url=https://example.supabase.co",
                        "vignanvault.supabase.service-role-key=   ",
                        "vignanvault.supabase.bucket=vignanvault-resources"
                )
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(IllegalStateException.class);
                });
    }

    @Test
    void prodProfile_validConfig_startsSuccessfully() {
        contextRunner
                .withPropertyValues(
                        "spring.profiles.active=prod",
                        "vignanvault.supabase.url=https://example.supabase.co",
                        "vignanvault.supabase.service-role-key=test-service-role-key",
                        "vignanvault.supabase.bucket=vignanvault-resources"
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(SupabaseProductionConfigValidator.class);
                });
    }

    @Test
    void devProfile_missingConfig_doesNotFailStartup() {
        contextRunner
                .withPropertyValues(
                        "spring.profiles.active=dev",
                        "vignanvault.supabase.url=",
                        "vignanvault.supabase.service-role-key="
                )
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).doesNotHaveBean(SupabaseProductionConfigValidator.class);
                });
    }
}
