package edu.vignan.vignanvault.folders.repository;

import edu.vignan.vignanvault.folders.entity.Folder;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FolderRepository extends JpaRepository<Folder, UUID> {

    Optional<Folder> findByIdAndDeletedFalse(UUID id);

    List<Folder> findByOfferingIdAndParentIsNullAndDeletedFalseOrderByNameAsc(UUID offeringId);

    List<Folder> findByOfferingIdAndParentIdAndDeletedFalseOrderByNameAsc(UUID offeringId, UUID parentId);

    List<Folder> findByParentIdAndDeletedFalse(UUID parentId);

    boolean existsByOfferingIdAndParentIsNullAndNameIgnoreCaseAndDeletedFalse(UUID offeringId, String name);

    boolean existsByOfferingIdAndParentIdAndNameIgnoreCaseAndDeletedFalse(
            UUID offeringId,
            UUID parentId,
            String name
    );
}
