package edu.vignan.vignanvault.folders.service;

import edu.vignan.vignanvault.academics.entity.SubjectOffering;
import edu.vignan.vignanvault.academics.service.OfferingAuthorizationService;
import edu.vignan.vignanvault.auth.entity.User;
import edu.vignan.vignanvault.auth.repository.UserRepository;
import edu.vignan.vignanvault.common.exception.ApiException;
import edu.vignan.vignanvault.files.entity.FileEntity;
import edu.vignan.vignanvault.files.repository.FileRepository;
import edu.vignan.vignanvault.folders.dto.CreateFolderRequest;
import edu.vignan.vignanvault.folders.dto.FolderResponse;
import edu.vignan.vignanvault.folders.dto.UpdateFolderRequest;
import edu.vignan.vignanvault.folders.entity.Folder;
import edu.vignan.vignanvault.folders.repository.FolderRepository;
import edu.vignan.vignanvault.security.UserPrincipal;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FolderService {

    private final FolderRepository folderRepository;
    private final FileRepository fileRepository;
    private final OfferingAuthorizationService authorizationService;
    private final UserRepository userRepository;

    public FolderService(
            FolderRepository folderRepository,
            FileRepository fileRepository,
            OfferingAuthorizationService authorizationService,
            UserRepository userRepository
    ) {
        this.folderRepository = folderRepository;
        this.fileRepository = fileRepository;
        this.authorizationService = authorizationService;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<FolderResponse> listFolders(UUID offeringId, UUID parentId, UserPrincipal principal) {
        authorizationService.requireReadAccess(offeringId, principal);

        if (parentId == null) {
            return folderRepository
                    .findByOfferingIdAndParentIsNullAndDeletedFalseOrderByNameAsc(offeringId)
                    .stream()
                    .map(this::toResponse)
                    .toList();
        }

        Folder parent = folderRepository.findByIdAndDeletedFalse(parentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Parent folder not found."));
        if (!parent.getOffering().getId().equals(offeringId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Parent folder does not belong to this offering.");
        }

        return folderRepository
                .findByOfferingIdAndParentIdAndDeletedFalseOrderByNameAsc(offeringId, parentId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public FolderResponse createFolder(CreateFolderRequest request, UserPrincipal principal) {
        SubjectOffering offering = authorizationService.requireWriteAccess(request.offeringId(), principal);
        String name = request.name().trim();
        if (name.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Folder name cannot be blank.");
        }

        Folder parent = null;
        if (request.parentId() != null) {
            parent = folderRepository.findByIdAndDeletedFalse(request.parentId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Parent folder not found."));
            if (!parent.getOffering().getId().equals(offering.getId())) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "Parent folder must belong to the same subject offering."
                );
            }
        }

        ensureUniqueName(offering.getId(), parent != null ? parent.getId() : null, name);

        User creator = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found."));

        Folder folder = new Folder(offering, parent, name, creator);
        folder = folderRepository.save(folder);
        return toResponse(folder);
    }

    @Transactional
    public FolderResponse updateFolder(UUID folderId, UpdateFolderRequest request, UserPrincipal principal) {
        Folder folder = folderRepository.findByIdAndDeletedFalse(folderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Folder not found."));

        UUID offeringId = folder.getOffering().getId();
        authorizationService.requireWriteAccess(offeringId, principal);

        String targetName = folder.getName();
        if (request.name() != null) {
            String trimmed = request.name().trim();
            if (trimmed.isEmpty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Folder name cannot be blank.");
            }
            targetName = trimmed;
        }

        Folder targetParent = folder.getParent();
        boolean parentChanged = false;

        if (Boolean.TRUE.equals(request.moveToRoot())) {
            targetParent = null;
            parentChanged = folder.getParent() != null;
        } else if (request.parentId() != null) {
            if (request.parentId().equals(folder.getId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot move a folder into itself.");
            }
            Folder candidate = folderRepository.findByIdAndDeletedFalse(request.parentId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Target parent folder not found."));
            if (!candidate.getOffering().getId().equals(offeringId)) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "Target parent folder must belong to the same subject offering."
                );
            }
            ensureNoCycle(folder.getId(), candidate);
            targetParent = candidate;
            parentChanged = folder.getParent() == null
                    || !folder.getParent().getId().equals(candidate.getId());
        }

        boolean nameChanged = !folder.getName().equalsIgnoreCase(targetName);
        if (nameChanged || parentChanged) {
            UUID targetParentId = targetParent != null ? targetParent.getId() : null;
            ensureUniqueName(offeringId, targetParentId, targetName);
        }

        folder.setName(targetName);
        folder.setParent(targetParent);
        folder = folderRepository.save(folder);
        return toResponse(folder);
    }

    @Transactional
    public void deleteFolder(UUID folderId, UserPrincipal principal) {
        Folder root = folderRepository.findByIdAndDeletedFalse(folderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Folder not found."));

        authorizationService.requireWriteAccess(root.getOffering().getId(), principal);

        Deque<Folder> queue = new ArrayDeque<>();
        queue.add(root);

        while (!queue.isEmpty()) {
            Folder current = queue.poll();
            List<Folder> children = folderRepository.findByParentIdAndDeletedFalse(current.getId());
            queue.addAll(children);
            current.markDeleted(principal.getId());
            folderRepository.save(current);

            List<FileEntity> filesInFolder = fileRepository.findByFolderIdAndDeletedFalse(current.getId());
            for (FileEntity file : filesInFolder) {
                file.markDeleted(principal.getId());
                fileRepository.save(file);
            }
        }
    }

    private void ensureNoCycle(UUID movingFolderId, Folder targetParent) {
        Folder cursor = targetParent;
        while (cursor != null) {
            if (Objects.equals(cursor.getId(), movingFolderId)) {
                throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "Cannot move a folder into its own descendant."
                );
            }
            cursor = cursor.getParent();
        }
    }

    private void ensureUniqueName(UUID offeringId, UUID parentId, String name) {
        boolean exists = parentId == null
                ? folderRepository.existsByOfferingIdAndParentIsNullAndNameIgnoreCaseAndDeletedFalse(offeringId, name)
                : folderRepository.existsByOfferingIdAndParentIdAndNameIgnoreCaseAndDeletedFalse(
                        offeringId, parentId, name);
        if (exists) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "A folder named '" + name + "' already exists in this location."
            );
        }
    }

    private FolderResponse toResponse(Folder f) {
        return new FolderResponse(
                f.getId(),
                f.getOffering().getId(),
                f.getParent() != null ? f.getParent().getId() : null,
                f.getName(),
                f.getCreatedBy().getName(),
                f.getCreatedAt(),
                f.getUpdatedAt()
        );
    }
}
