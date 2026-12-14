package vn.timpte.backend.auth.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import vn.timpte.backend.auth.entity.AdminUser;

public interface AdminUserRepository extends JpaRepository<AdminUser, String> {

    Optional<AdminUser> findByEmailIgnoreCaseAndDeletedAtIsNull(String email);

    Optional<AdminUser> findByIdAndDeletedAtIsNull(String id);
}
