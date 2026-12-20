package edu.vignan.vignanvault.folders.controller;

import edu.vignan.vignanvault.folders.dto.CreateFolderRequest;
import edu.vignan.vignanvault.folders.dto.FolderResponse;
import edu.vignan.vignanvault.folders.dto.UpdateFolderRequest;
import edu.vignan.vignanvault.folders.service.FolderService;
import edu.vignan.vignanvault.security.UserPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class FolderController {

    private final FolderService folderService;

    public FolderController(FolderService folderService) {
        this.folderService = folderService;
    }

    @GetMapping("/offerings/{offeringId}/folders")
    public ResponseEntity<List<FolderResponse>> listFolders(
            @PathVariable UUID offeringId,
            @RequestParam(required = false) UUID parentId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(folderService.listFolders(offeringId, parentId, principal));
    }

    @PostMapping("/folders")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<FolderResponse> createFolder(
            @Valid @RequestBody CreateFolderRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(folderService.createFolder(request, principal));
    }

    @PatchMapping("/folders/{folderId}")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<FolderResponse> updateFolder(
            @PathVariable UUID folderId,
            @Valid @RequestBody UpdateFolderRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(folderService.updateFolder(folderId, request, principal));
    }

    @DeleteMapping("/folders/{folderId}")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<Void> deleteFolder(
            @PathVariable UUID folderId,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        folderService.deleteFolder(folderId, principal);
        return ResponseEntity.noContent().build();
    }
}
