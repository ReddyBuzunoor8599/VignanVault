package edu.vignan.vignanvault.files.repository;

import edu.vignan.vignanvault.files.entity.FileVersion;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FileVersionRepository extends JpaRepository<FileVersion, UUID> {

    @Query("""
            SELECT v FROM FileVersion v
            JOIN FETCH v.uploadedBy
            WHERE v.file.id = :fileId
            ORDER BY v.versionNumber DESC
            """)
    List<FileVersion> findByFileIdWithUploaderOrderByVersionNumberDesc(@Param("fileId") UUID fileId);

    @Query("""
            SELECT v FROM FileVersion v
            JOIN FETCH v.uploadedBy
            WHERE v.id = :versionId
              AND v.file.id = :fileId
            """)
    Optional<FileVersion> findByIdAndFileIdWithUploader(
            @Param("versionId") UUID versionId,
            @Param("fileId") UUID fileId
    );

    @Query("SELECT COALESCE(MAX(v.versionNumber), 0) FROM FileVersion v WHERE v.file.id = :fileId")
    int findMaxVersionNumber(@Param("fileId") UUID fileId);

    boolean existsByStoragePath(String storagePath);
}
