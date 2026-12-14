package vn.timpte.backend.leads.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.timpte.backend.leads.entity.LeadStatusHistory;

public interface LeadStatusHistoryRepository extends JpaRepository<LeadStatusHistory, String> {

    List<LeadStatusHistory> findByLeadIdOrderByChangedAtAsc(String leadId);
}
