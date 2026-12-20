package edu.vignan.vignanvault.files.repository;

import edu.vignan.vignanvault.files.entity.DownloadHistory;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DownloadHistoryRepository extends JpaRepository<DownloadHistory, UUID> {

    long countByFileId(UUID fileId);
}
