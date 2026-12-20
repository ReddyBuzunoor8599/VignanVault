package edu.vignan.vignanvault.storage;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Fails application startup under the 'prod' profile when required Supabase Storage
 * configuration is missing or blank. Never logs secret values.
 */
@Component
@Profile("prod")
public class SupabaseProductionConfigValidator {

    public SupabaseProductionConfigValidator(StorageProperties properties) {
        if (isBlank(properties.getUrl())
                || isBlank(properties.getServiceRoleKey())
                || isBlank(properties.getBucket())) {
            throw new IllegalStateException(
                    "Missing required Supabase Storage configuration for 'prod' profile: "
                    + "SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY, and SUPABASE_BUCKET must be configured."
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
