package edu.vignan.vignanvault.files.controller;

import edu.vignan.vignanvault.files.dto.DownloadUrlResponse;
import edu.vignan.vignanvault.files.dto.FileResponse;
import edu.vignan.vignanvault.files.dto.FileVersionResponse;
import edu.vignan.vignanvault.files.dto.PagedResponse;
import edu.vignan.vignanvault.files.service.FileService;
import edu.vignan.vignanvault.security.UserPrincipal;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    @PostMapping(value = "/offerings/{offeringId}/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<FileResponse> uploadFile(
            @PathVariable UUID offeringId,
            @RequestParam(required = false) UUID folderId,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) String description,
            @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        FileResponse response = fileService.uploadFile(
                offeringId, folderId, title, topic, description, file, principal
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/offerings/{offeringId}/files")
    public ResponseEntity<PagedResponse<FileResponse>> listFilesByOffering(
            @PathVariable UUID offeringId,
            @RequestParam(required = false) UUID folderId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "updatedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(
                fileService.listFilesByOffering(offeringId, folderId, page, size, sortBy, sortDir, principal)
        );
    }

    @GetMapping("/folders/{folderId}/files")
    public ResponseEntity<PagedResponse<FileResponse>> listFilesByFolder(
            @PathVariable UUID folderId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "updatedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(
                fileService.listFilesByFolder(folderId, page, size, sortBy, sortDir, principal)
        );
    }

    @GetMapping("/files/{fileId}")
    public ResponseEntity<FileResponse> getFileDetails(
            @PathVariable UUID fileId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(fileService.getFileDetails(fileId, principal));
    }

    @PostMapping(value = "/files/{fileId}/versions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<FileResponse> replaceFile(
            @PathVariable UUID fileId,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) String description,
            @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(fileService.replaceFile(fileId, file, title, topic, description, principal));
    }

    @GetMapping("/files/{fileId}/versions")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<List<FileVersionResponse>> getVersionHistory(
            @PathVariable UUID fileId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(fileService.getVersionHistory(fileId, principal));
    }

    @PostMapping("/files/{fileId}/versions/{versionId}/restore")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<FileResponse> restoreVersion(
            @PathVariable UUID fileId,
            @PathVariable UUID versionId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(fileService.restoreVersion(fileId, versionId, principal));
    }

    @DeleteMapping("/files/{fileId}")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<Void> deleteFile(
            @PathVariable UUID fileId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        fileService.deleteFile(fileId, principal);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/files/{fileId}/download-url")
    public ResponseEntity<DownloadUrlResponse> generateDownloadUrl(
            @PathVariable UUID fileId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(fileService.generateDownloadUrl(fileId, principal));
    }
}
