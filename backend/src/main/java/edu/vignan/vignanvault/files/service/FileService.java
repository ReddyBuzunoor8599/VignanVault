package edu.vignan.vignanvault.files.service;

import edu.vignan.vignanvault.academics.entity.SubjectOffering;
import edu.vignan.vignanvault.academics.service.OfferingAuthorizationService;
import edu.vignan.vignanvault.auth.entity.User;
import edu.vignan.vignanvault.auth.repository.UserRepository;
import edu.vignan.vignanvault.common.exception.ApiException;
import edu.vignan.vignanvault.files.dto.DownloadUrlResponse;
import edu.vignan.vignanvault.files.dto.FileResponse;
import edu.vignan.vignanvault.files.dto.FileVersionResponse;
import edu.vignan.vignanvault.files.dto.PagedResponse;
import edu.vignan.vignanvault.files.entity.DownloadHistory;
import edu.vignan.vignanvault.files.entity.FileEntity;
import edu.vignan.vignanvault.files.entity.FileVersion;
import edu.vignan.vignanvault.files.repository.DownloadHistoryRepository;
import edu.vignan.vignanvault.files.repository.FileRepository;
import edu.vignan.vignanvault.files.repository.FileVersionRepository;
import edu.vignan.vignanvault.files.validation.FileValidationService;
import edu.vignan.vignanvault.files.validation.ValidatedFile;
import edu.vignan.vignanvault.folders.entity.Folder;
import edu.vignan.vignanvault.folders.repository.FolderRepository;
import edu.vignan.vignanvault.security.UserPrincipal;
import edu.vignan.vignanvault.storage.StorageException;
import edu.vignan.vignanvault.storage.StorageOutboxService;
import edu.vignan.vignanvault.storage.StorageProperties;
import edu.vignan.vignanvault.storage.StorageService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileService {

    private static final Logger log = LoggerFactory.getLogger(FileService.class);
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("createdAt", "updatedAt", "title", "downloadCount");

    private final FileRepository fileRepository;
    private final FileVersionRepository fileVersionRepository;
    private final DownloadHistoryRepository downloadHistoryRepository;
    private final FolderRepository folderRepository;
    private final UserRepository userRepository;
    private final OfferingAuthorizationService authorizationService;
    private final FileValidationService validationService;
    private final StorageService storageService;
    private final StorageProperties storageProperties;
    private final StorageOutboxService storageOutboxService;
    private final TransactionTemplate transactionTemplate;

    public FileService(
            FileRepository fileRepository,
            FileVersionRepository fileVersionRepository,
            DownloadHistoryRepository downloadHistoryRepository,
            FolderRepository folderRepository,
            UserRepository userRepository,
            OfferingAuthorizationService authorizationService,
            FileValidationService validationService,
            StorageService storageService,
            StorageProperties storageProperties,
            StorageOutboxService storageOutboxService,
            TransactionTemplate transactionTemplate
    ) {
        this.fileRepository = fileRepository;
        this.fileVersionRepository = fileVersionRepository;
        this.downloadHistoryRepository = downloadHistoryRepository;
        this.folderRepository = folderRepository;
        this.userRepository = userRepository;
        this.authorizationService = authorizationService;
        this.validationService = validationService;
        this.storageService = storageService;
        this.storageProperties = storageProperties;
        this.storageOutboxService = storageOutboxService;
        this.transactionTemplate = transactionTemplate;
    }

    public FileResponse uploadFile(
            UUID offeringId,
            UUID folderId,
            String title,
            String topic,
            String description,
            MultipartFile multipartFile,
            UserPrincipal principal
    ) {
        SubjectOffering offering = authorizationService.requireWriteAccess(offeringId, principal);
        Folder folder = resolveActiveFolderForOffering(offeringId, folderId);

        try (ValidatedFile validated = validationService.validate(multipartFile)) {
            String resolvedTitle = (title != null && !title.isBlank())
                    ? title.trim()
                    : validated.sanitizedFilename();
            if (resolvedTitle.length() > 255) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Title must not exceed 255 characters.");
            }

            String bucket = storageProperties.getBucket();
            String objectKey = generateObjectKey(offeringId);

            uploadToStorageOrThrow(
                    bucket, objectKey, validated.tempFile(), validated.sizeBytes(), validated.mimeType()
            );

            try {
                FileResponse response = transactionTemplate.execute(status -> {
                    User uploader = userRepository.findById(principal.getId())
                            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found."));

                    FileEntity file = new FileEntity(
                            offering,
                            folder,
                            resolvedTitle,
                            normalizeOptional(topic, 255),
                            normalizeOptional(description, 4000),
                            uploader
                    );
                    file = fileRepository.saveAndFlush(file);

                    FileVersion version = new FileVersion(
                            file,
                            1,
                            validated.sanitizedFilename(),
                            validated.mimeType(),
                            validated.sizeBytes(),
                            objectKey,
                            validated.sha256Checksum(),
                            uploader
                    );
                    version = fileVersionRepository.saveAndFlush(version);

                    file.setCurrentVersion(version);
                    file = fileRepository.saveAndFlush(file);
                    return toFileResponse(file, version);
                });

                if (response == null) {
                    throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to persist file metadata.");
                }
                return response;
            } catch (RuntimeException ex) {
                compensateUploadedObject(bucket, objectKey, "DB persistence failed after upload: " + ex.getMessage());
                throw ex;
            }
        }
    }

    public FileResponse replaceFile(
            UUID fileId,
            MultipartFile multipartFile,
            String title,
            String topic,
            String description,
            UserPrincipal principal
    ) {
        FileEntity existing = requireActiveAccessibleFileForWrite(fileId, principal);

        try (ValidatedFile validated = validationService.validate(multipartFile)) {
            String bucket = storageProperties.getBucket();
            String objectKey = generateObjectKey(existing.getOffering().getId());

            uploadToStorageOrThrow(
                    bucket, objectKey, validated.tempFile(), validated.sizeBytes(), validated.mimeType()
            );

            try {
                FileResponse response = transactionTemplate.execute(status -> {
                    FileEntity file = requireLockedActiveFileForWrite(fileId, principal);
                    User uploader = userRepository.findById(principal.getId())
                            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found."));

                    int nextVersion = fileVersionRepository.findMaxVersionNumber(file.getId()) + 1;
                    FileVersion version = new FileVersion(
                            file,
                            nextVersion,
                            validated.sanitizedFilename(),
                            validated.mimeType(),
                            validated.sizeBytes(),
                            objectKey,
                            validated.sha256Checksum(),
                            uploader
                    );
                    version = fileVersionRepository.saveAndFlush(version);

                    if (title != null && !title.isBlank()) {
                        String trimmedTitle = title.trim();
                        if (trimmedTitle.length() > 255) {
                            throw new ApiException(HttpStatus.BAD_REQUEST, "Title must not exceed 255 characters.");
                        }
                        file.setTitle(trimmedTitle);
                    }
                    if (topic != null) {
                        file.setTopic(normalizeOptional(topic, 255));
                    }
                    if (description != null) {
                        file.setDescription(normalizeOptional(description, 4000));
                    }
                    file.setCurrentVersion(version);
                    file = fileRepository.saveAndFlush(file);
                    return toFileResponse(file, version);
                });

                if (response == null) {
                    throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to persist new file version.");
                }
                return response;
            } catch (RuntimeException ex) {
                compensateUploadedObject(bucket, objectKey, "DB persistence failed after replace: " + ex.getMessage());
                throw ex;
            }
        }
    }

    public FileResponse restoreVersion(UUID fileId, UUID versionId, UserPrincipal principal) {
        FileEntity existing = requireActiveAccessibleFileForWrite(fileId, principal);
        FileVersion sourceVersion = fileVersionRepository.findByIdAndFileIdWithUploader(versionId, fileId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "File version not found for this file."));

        String bucket = storageProperties.getBucket();
        Path tempFile;
        try {
            tempFile = Files.createTempFile("vignanvault-restore-", ".tmp");
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to stage version restoration.");
        }

        String newObjectKey = generateObjectKey(existing.getOffering().getId());
        try {
            try {
                storageService.downloadToFile(bucket, sourceVersion.getStoragePath(), tempFile);
            } catch (StorageException ex) {
                throw new ApiException(
                        HttpStatus.BAD_GATEWAY,
                        "Failed to retrieve historical version content from storage."
                );
            }

            long stagedSize;
            try {
                stagedSize = Files.size(tempFile);
            } catch (IOException ex) {
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to read staged version file.");
            }

            uploadToStorageOrThrow(bucket, newObjectKey, tempFile, stagedSize, sourceVersion.getMimeType());
        } finally {
            deleteTempQuietly(tempFile);
        }

        try {
            FileResponse response = transactionTemplate.execute(status -> {
                FileEntity file = requireLockedActiveFileForWrite(fileId, principal);
                FileVersion verifiedSource = fileVersionRepository.findByIdAndFileIdWithUploader(versionId, fileId)
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "File version not found for this file."));
                User uploader = userRepository.findById(principal.getId())
                        .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found."));

                int nextVersion = fileVersionRepository.findMaxVersionNumber(file.getId()) + 1;
                FileVersion restoredVersion = new FileVersion(
                        file,
                        nextVersion,
                        verifiedSource.getOriginalFilename(),
                        verifiedSource.getMimeType(),
                        verifiedSource.getSizeBytes(),
                        newObjectKey,
                        verifiedSource.getChecksumSha256(),
                        uploader
                );
                restoredVersion = fileVersionRepository.saveAndFlush(restoredVersion);

                file.setCurrentVersion(restoredVersion);
                file = fileRepository.saveAndFlush(file);
                return toFileResponse(file, restoredVersion);
            });

            if (response == null) {
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to persist restored file version.");
            }
            return response;
        } catch (RuntimeException ex) {
            compensateUploadedObject(bucket, newObjectKey, "DB persistence failed after restore: " + ex.getMessage());
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public PagedResponse<FileResponse> listFilesByOffering(
            UUID offeringId,
            UUID folderId,
            int page,
            int size,
            String sortBy,
            String sortDir,
            UserPrincipal principal
    ) {
        authorizationService.requireReadAccess(offeringId, principal);
        Pageable pageable = buildPageable(page, size, sortBy, sortDir);

        Page<FileEntity> result;
        if (folderId != null) {
            resolveActiveFolderForOffering(offeringId, folderId);
            result = fileRepository.findActiveByOfferingIdAndFolderId(offeringId, folderId, pageable);
        } else {
            result = fileRepository.findActiveByOfferingId(offeringId, pageable);
        }

        return PagedResponse.from(result.map(f -> toFileResponse(f, f.getCurrentVersion())));
    }

    @Transactional(readOnly = true)
    public PagedResponse<FileResponse> listFilesByFolder(
            UUID folderId,
            int page,
            int size,
            String sortBy,
            String sortDir,
            UserPrincipal principal
    ) {
        Folder folder = folderRepository.findByIdAndDeletedFalse(folderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Folder not found."));
        UUID offeringId = folder.getOffering().getId();
        authorizationService.requireReadAccess(offeringId, principal);

        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        Page<FileEntity> result = fileRepository.findActiveByOfferingIdAndFolderId(offeringId, folderId, pageable);
        return PagedResponse.from(result.map(f -> toFileResponse(f, f.getCurrentVersion())));
    }

    @Transactional(readOnly = true)
    public FileResponse getFileDetails(UUID fileId, UserPrincipal principal) {
        FileEntity file = requireActiveAccessibleFileForRead(fileId, principal);
        return toFileResponse(file, file.getCurrentVersion());
    }

    @Transactional(readOnly = true)
    public List<FileVersionResponse> getVersionHistory(UUID fileId, UserPrincipal principal) {
        FileEntity file = requireActiveAccessibleFileForWrite(fileId, principal);
        UUID currentVersionId = file.getCurrentVersion() != null ? file.getCurrentVersion().getId() : null;

        return fileVersionRepository.findByFileIdWithUploaderOrderByVersionNumberDesc(fileId)
                .stream()
                .map(v -> new FileVersionResponse(
                        v.getId(),
                        fileId,
                        v.getVersionNumber(),
                        v.getOriginalFilename(),
                        v.getMimeType(),
                        v.getSizeBytes(),
                        v.getChecksumSha256(),
                        v.getUploadedBy().getName(),
                        v.getUploadedAt(),
                        v.getId().equals(currentVersionId)
                ))
                .toList();
    }

    @Transactional
    public void deleteFile(UUID fileId, UserPrincipal principal) {
        FileEntity file = requireActiveAccessibleFileForWrite(fileId, principal);
        file.markDeleted(principal.getId());
        fileRepository.save(file);
    }

    @Transactional
    public DownloadUrlResponse generateDownloadUrl(UUID fileId, UserPrincipal principal) {
        FileEntity file = requireActiveAccessibleFileForRead(fileId, principal);
        FileVersion currentVersion = file.getCurrentVersion();
        if (currentVersion == null) {
            throw new ApiException(HttpStatus.CONFLICT, "File has no active version available for download.");
        }

        int ttlSeconds = storageProperties.getSignedUrlTtlSeconds();
        String signedUrl;
        try {
            signedUrl = storageService.createSignedDownloadUrl(
                    storageProperties.getBucket(),
                    currentVersion.getStoragePath(),
                    currentVersion.getOriginalFilename(),
                    ttlSeconds
            );
        } catch (StorageException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Unable to generate secure download URL.");
        }

        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found."));

        downloadHistoryRepository.save(new DownloadHistory(user, file, currentVersion));
        file.incrementDownloadCount();
        fileRepository.save(file);

        return new DownloadUrlResponse(
                file.getId(),
                currentVersion.getId(),
                currentVersion.getVersionNumber(),
                currentVersion.getOriginalFilename(),
                currentVersion.getMimeType(),
                currentVersion.getSizeBytes(),
                signedUrl,
                ttlSeconds,
                Instant.now().plusSeconds(ttlSeconds),
                "SIGNED_URL_REQUEST"
        );
    }

    private FileEntity requireActiveAccessibleFileForRead(UUID fileId, UserPrincipal principal) {
        FileEntity file = fileRepository.findActiveByIdWithDetails(fileId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "File not found."));
        if (file.getFolder() != null && file.getFolder().isDeleted()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "File not found.");
        }
        authorizationService.requireReadAccess(file.getOffering().getId(), principal);
        return file;
    }

    private FileEntity requireActiveAccessibleFileForWrite(UUID fileId, UserPrincipal principal) {
        FileEntity file = fileRepository.findActiveByIdWithDetails(fileId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "File not found."));
        if (file.getFolder() != null && file.getFolder().isDeleted()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "File not found.");
        }
        authorizationService.requireWriteAccess(file.getOffering().getId(), principal);
        return file;
    }

    private FileEntity requireLockedActiveFileForWrite(UUID fileId, UserPrincipal principal) {
        FileEntity file = fileRepository.findActiveByIdForUpdate(fileId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "File not found."));
        if (file.getFolder() != null && file.getFolder().isDeleted()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "File not found.");
        }
        authorizationService.requireWriteAccess(file.getOffering().getId(), principal);
        return file;
    }

    private Folder resolveActiveFolderForOffering(UUID offeringId, UUID folderId) {
        if (folderId == null) {
            return null;
        }
        Folder folder = folderRepository.findByIdAndDeletedFalse(folderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Folder not found."));
        if (!folder.getOffering().getId().equals(offeringId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Folder does not belong to this subject offering.");
        }
        return folder;
    }

    private void uploadToStorageOrThrow(
            String bucket,
            String objectKey,
            Path contentPath,
            long contentLength,
            String mimeType
    ) {
        try {
            storageService.upload(bucket, objectKey, contentPath, contentLength, mimeType);
        } catch (StorageException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Storage upload failed: " + ex.getMessage());
        }
    }

    private void deleteTempQuietly(Path tempFile) {
        if (tempFile != null) {
            try {
                Files.deleteIfExists(tempFile);
            } catch (IOException ignored) {
                // Best-effort cleanup
            }
        }
    }

    private void compensateUploadedObject(String bucket, String objectKey, String reason) {
        try {
            storageService.delete(bucket, objectKey);
            log.info("Compensated orphaned storage object immediately: key={}", objectKey);
        } catch (Exception cleanupEx) {
            log.warn("Immediate compensation failed for key={}, enqueueing outbox: {}",
                    objectKey, cleanupEx.getMessage());
            storageOutboxService.enqueueDeletion(bucket, objectKey, reason + " | cleanup error: " + cleanupEx.getMessage());
        }
    }

    private String generateObjectKey(UUID offeringId) {
        return "offerings/" + offeringId + "/files/" + UUID.randomUUID() + "/" + UUID.randomUUID();
    }

    private Pageable buildPageable(int page, int size, String sortBy, String sortDir) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String safeSortBy = (sortBy != null && ALLOWED_SORT_FIELDS.contains(sortBy)) ? sortBy : "updatedAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(safePage, safeSize, Sort.by(direction, safeSortBy));
    }

    private String normalizeOptional(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > maxLength) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Field exceeds maximum length of " + maxLength + " characters.");
        }
        return trimmed;
    }

    private FileResponse toFileResponse(FileEntity f, FileVersion v) {
        return new FileResponse(
                f.getId(),
                f.getOffering().getId(),
                f.getFolder() != null ? f.getFolder().getId() : null,
                f.getFolder() != null ? f.getFolder().getName() : null,
                f.getTitle(),
                f.getTopic(),
                f.getDescription(),
                f.getDownloadCount(),
                v != null ? v.getId() : null,
                v != null ? v.getVersionNumber() : 0,
                v != null ? v.getOriginalFilename() : null,
                v != null ? v.getMimeType() : null,
                v != null ? v.getSizeBytes() : 0L,
                v != null ? v.getChecksumSha256() : null,
                f.getCreatedBy().getName(),
                f.getCreatedAt(),
                f.getUpdatedAt()
        );
    }
}
