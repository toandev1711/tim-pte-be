package vn.timpte.backend.undo.service.impl;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.undo.dto.UndoResult;
import vn.timpte.backend.undo.dto.UndoSnapshot;
import vn.timpte.backend.undo.dto.UndoTicket;
import vn.timpte.backend.undo.service.UndoHandler;
import vn.timpte.backend.undo.service.UndoService;

@Service
public class UndoServiceImpl implements UndoService {

    private static final Duration KEEP = Duration.ofSeconds(30);
    private static final Duration OFFER = Duration.ofSeconds(7);

    private record Entry(String entityType, List<UndoSnapshot> snapshots, Instant expiresAt) {
    }

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private final Map<String, UndoHandler> handlers;
    private final Clock clock;

    public UndoServiceImpl(List<UndoHandler> handlers, Clock clock) {
        this.handlers = handlers.stream().collect(Collectors.toMap(UndoHandler::entityType, Function.identity()));
        this.clock = clock;
    }

    @Override
    public UndoTicket remember(String entityType, List<UndoSnapshot> snapshots) {
        Instant now = clock.instant();
        entries.values().removeIf(entry -> entry.expiresAt().isBefore(now));
        String token = "u_" + UUID.randomUUID().toString().replace("-", "");
        entries.put(token, new Entry(entityType, List.copyOf(snapshots), now.plus(KEEP)));
        return new UndoTicket(token, Times.iso(now.plus(OFFER)));
    }

    @Override
    @Transactional
    public UndoResult undo(String token, String actorId) {
        Entry entry = token == null ? null : entries.remove(token);
        if (entry == null || entry.expiresAt().isBefore(clock.instant())) throw new AppException(ErrorCode.UNDO_EXPIRED);
        UndoHandler handler = handlers.get(entry.entityType());
        if (handler == null) throw new AppException(ErrorCode.UNDO_EXPIRED);
        List<String> restored = new ArrayList<>();
        for (UndoSnapshot snapshot : entry.snapshots()) {
            if (handler.restore(snapshot.id(), snapshot.values(), actorId)) restored.add(snapshot.id());
        }
        return new UndoResult(restored);
    }
}
