package vn.timpte.backend.auth.seed;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.auth.entity.AdminUser;
import vn.timpte.backend.auth.repository.AdminUserRepository;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.seed.SeedContributor;

/** Staff accounts of the seed data (demo: admin@timpte.vn / Tim@2026). */
@Component
public class AdminUserSeed implements SeedContributor {

    private final AdminUserRepository repository;
    private final Clock clock;

    public AdminUserSeed(AdminUserRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public Set<String> collections() {
        return Set.of("adminUsers");
    }

    @Override
    public void seed(String collection, JsonNode value) {
        for (JsonNode item : value) {
            AdminUser user = new AdminUser();
            user.setId(item.path("id").asString());
            user.setEmail(item.path("email").asString());
            user.setFullName(item.path("fullName").asString(null));
            user.setRole(item.path("role").asString("ADMIN"));
            user.setPasswordHash(item.path("passwordHash").asString(null));
            user.setPasswordSalt(item.path("passwordSalt").asString(null));
            user.setIsDisabled(item.path("isDisabled").asBoolean(false));
            Instant created = Times.parse(item.path("createdAt").asString(null));
            user.setCreatedAt(created == null ? clock.instant() : created);
            user.setCreatedBy(item.path("createdBy").asString(null));
            Instant updated = Times.parse(item.path("updatedAt").asString(null));
            user.setUpdatedAt(updated == null ? user.getCreatedAt() : updated);
            user.setUpdatedBy(item.path("updatedBy").asString(null));
            user.setDeletedAt(Times.parse(item.path("deletedAt").asString(null)));
            repository.save(user);
        }
    }
}
