package vn.timpte.backend.audit.service.impl;

import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import vn.timpte.backend.audit.entity.AuditLog;
import vn.timpte.backend.audit.repository.AuditLogRepository;
import vn.timpte.backend.audit.service.AuditService;

@Service
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository repository;
    private final JsonMapper mapper;
    private final Clock clock;

    public AuditServiceImpl(AuditLogRepository repository, JsonMapper mapper, Clock clock) {
        this.repository = repository;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void record(String actorId, String action, String entityType, String entityId, Object before, Object after) {
        AuditLog log = new AuditLog();
        log.setId(UUID.randomUUID().toString());
        log.setActorId(actorId);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setBeforeValue(toJson(before));
        log.setAfterValue(toJson(after));
        log.setCreatedAt(clock.instant());
        repository.save(log);
    }

    private JsonNode toJson(Object value) {
        if (value == null) return null;
        return value instanceof JsonNode node ? node : mapper.valueToTree(value);
    }
}
