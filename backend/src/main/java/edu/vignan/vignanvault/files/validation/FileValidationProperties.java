package edu.vignan.vignanvault.files.validation;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "vignanvault.files")
public class FileValidationProperties {

    private long maxSizeBytes = 52_428_800L; // 50 MB

    public long getMaxSizeBytes() { return maxSizeBytes; }
    public void setMaxSizeBytes(long maxSizeBytes) { this.maxSizeBytes = maxSizeBytes; }
}
