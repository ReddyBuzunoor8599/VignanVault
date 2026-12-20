package edu.vignan.vignanvault.files.repository;

import edu.vignan.vignanvault.files.entity.FileEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FileRepository extends JpaRepository<FileEntity, UUID> {

    @EntityGraph(attributePaths = {"currentVersion", "createdBy", "folder"})
    @Query("""
            SELECT f FROM FileEntity f
            WHERE f.offering.id = :offeringId
              AND f.deleted = false
              AND (f.folder IS NULL OR f.folder.deleted = false)
            """)
    Page<FileEntity> findActiveByOfferingId(@Param("offeringId") UUID offeringId, Pageable pageable);

    @EntityGraph(attributePaths = {"currentVersion", "createdBy", "folder"})
    @Query("""
            SELECT f FROM FileEntity f
            WHERE f.offering.id = :offeringId
              AND f.folder.id = :folderId
              AND f.deleted = false
              AND f.folder.deleted = false
            """)
    Page<FileEntity> findActiveByOfferingIdAndFolderId(
            @Param("offeringId") UUID offeringId,
            @Param("folderId") UUID folderId,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"offering", "folder", "currentVersion", "createdBy"})
    @Query("""
            SELECT f FROM FileEntity f
            WHERE f.id = :fileId
              AND f.deleted = false
            """)
    Optional<FileEntity> findActiveByIdWithDetails(@Param("fileId") UUID fileId);

    // Native FOR UPDATE works identically on both PostgreSQL and H2 (avoids Hibernate PG's FOR NO KEY UPDATE on H2)
    @Query(value = "SELECT * FROM files WHERE id = :fileId AND is_deleted = false FOR UPDATE", nativeQuery = true)
    Optional<FileEntity> findActiveByIdForUpdate(@Param("fileId") UUID fileId);

    List<FileEntity> findByFolderIdAndDeletedFalse(UUID folderId);
}
