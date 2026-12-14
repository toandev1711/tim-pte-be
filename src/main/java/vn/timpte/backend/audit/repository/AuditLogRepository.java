package vn.timpte.backend.audit.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.timpte.backend.audit.entity.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, String> {

    List<AuditLog> findByEntityTypeAndEntityIdOrderByCreatedAtDesc(String entityType, String entityId);
}
