package edu.vignan.vignanvault.storage;

public enum StorageDeletionOutboxStatus {
    PENDING,
    PROCESSING,
    COMPLETED,
    FAILED
}
