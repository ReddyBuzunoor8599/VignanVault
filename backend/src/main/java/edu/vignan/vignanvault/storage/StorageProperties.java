package edu.vignan.vignanvault.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "vignanvault.supabase")
public class StorageProperties {

    private String url = "";
    private String serviceRoleKey = "";
    private String bucket = "vignanvault-resources";
    private int signedUrlTtlSeconds = 300;
    private int connectTimeoutMs = 5000;
    private int readTimeoutMs = 30000;
    private int outboxMaxRetries = 5;
    private int outboxBatchSize = 25;
    private long outboxRetryBaseSeconds = 30;
    private long outboxLeaseSeconds = 120;

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getServiceRoleKey() { return serviceRoleKey; }
    public void setServiceRoleKey(String serviceRoleKey) { this.serviceRoleKey = serviceRoleKey; }

    public String getBucket() { return bucket; }
    public void setBucket(String bucket) { this.bucket = bucket; }

    public int getSignedUrlTtlSeconds() { return signedUrlTtlSeconds; }
    public void setSignedUrlTtlSeconds(int signedUrlTtlSeconds) { this.signedUrlTtlSeconds = signedUrlTtlSeconds; }

    public int getConnectTimeoutMs() { return connectTimeoutMs; }
    public void setConnectTimeoutMs(int connectTimeoutMs) { this.connectTimeoutMs = connectTimeoutMs; }

    public int getReadTimeoutMs() { return readTimeoutMs; }
    public void setReadTimeoutMs(int readTimeoutMs) { this.readTimeoutMs = readTimeoutMs; }

    public int getOutboxMaxRetries() { return outboxMaxRetries; }
    public void setOutboxMaxRetries(int outboxMaxRetries) { this.outboxMaxRetries = outboxMaxRetries; }

    public int getOutboxBatchSize() { return outboxBatchSize; }
    public void setOutboxBatchSize(int outboxBatchSize) { this.outboxBatchSize = outboxBatchSize; }

    public long getOutboxRetryBaseSeconds() { return outboxRetryBaseSeconds; }
    public void setOutboxRetryBaseSeconds(long outboxRetryBaseSeconds) { this.outboxRetryBaseSeconds = outboxRetryBaseSeconds; }

    public long getOutboxLeaseSeconds() { return outboxLeaseSeconds; }
    public void setOutboxLeaseSeconds(long outboxLeaseSeconds) { this.outboxLeaseSeconds = outboxLeaseSeconds; }
}
