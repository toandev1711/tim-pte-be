package vn.timpte.backend.leads.service.impl;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;
import vn.timpte.backend.audit.service.AuditService;
import vn.timpte.backend.common.enums.Enums;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.exception.ErrorDetail;
import vn.timpte.backend.common.persistence.EntityAudit;
import vn.timpte.backend.common.response.PageResult;
import vn.timpte.backend.common.util.LooseJson;
import vn.timpte.backend.common.util.Slugs;
import vn.timpte.backend.common.web.ListQuery;
import vn.timpte.backend.courses.service.CourseLookupService;
import vn.timpte.backend.leads.dto.LeadBulkResponse;
import vn.timpte.backend.leads.dto.LeadCreatedResponse;
import vn.timpte.backend.leads.dto.LeadDeletedResponse;
import vn.timpte.backend.leads.dto.LeadResponse;
import vn.timpte.backend.leads.dto.LeadStats;
import vn.timpte.backend.leads.dto.LeadStatusCount;
import vn.timpte.backend.leads.entity.Lead;
import vn.timpte.backend.leads.entity.LeadStatusHistory;
import vn.timpte.backend.leads.repository.LeadRepository;
import vn.timpte.backend.leads.repository.LeadStatusHistoryRepository;
import vn.timpte.backend.leads.service.LeadService;
import vn.timpte.backend.undo.dto.UndoSnapshot;
import vn.timpte.backend.undo.dto.UndoTicket;
import vn.timpte.backend.undo.service.UndoService;

@Service
public class LeadServiceImpl implements LeadService {

    /** Entity type of audit entries and undo snapshots. */
    static final String NAME = "leads";
    private static final List<String> STATUSES = List.copyOf(Enums.LEAD_STATUS.keySet());
    private static final Pattern PHONE = Pattern.compile("^0\\d{9}$");
    private static final Pattern SPACES = Pattern.compile("[" + LooseJson.JS_SPACE + "]");
    private static final DateTimeFormatter TIME_VN = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private final LeadRepository repository;
    private final LeadStatusHistoryRepository histories;
    private final CourseLookupService courses;
    private final AuditService audit;
    private final UndoService undo;
    private final Clock clock;

    public LeadServiceImpl(LeadRepository repository, LeadStatusHistoryRepository histories, CourseLookupService courses, AuditService audit,
                           UndoService undo, Clock clock) {
        this.repository = repository;
        this.histories = histories;
        this.courses = courses;
        this.audit = audit;
        this.undo = undo;
        this.clock = clock;
    }

    /* --------------------------------------------------------------- public */

    @Override
    @Transactional
    public LeadCreatedResponse create(JsonNode body) {
        Lead lead = build(LooseJson.object(body));
        EntityAudit.created(lead, null, now());
        lead.setSeq(repository.maxSeq() + 1);
        repository.save(lead);
        audit.record(null, "CREATE", NAME, lead.getId(), null, LeadViews.of(lead));
        return new LeadCreatedResponse(lead.getId(), lead.getStatus(), LeadViews.of(lead).createdAt());
    }

    /* ---------------------------------------------------------------- admin */

    @Override
    @Transactional(readOnly = true)
    public PageResult<LeadResponse> list(Map<String, String> params) {
        ListQuery query = ListQuery.from(params, "createdAt:desc");
        Filtered filtered = filtered(params);
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("ALL", filtered.matching().size());
        STATUSES.forEach(status -> counts.put(status, 0));
        filtered.matching().forEach(lead -> counts.merge(String.valueOf(lead.getStatus()), 1, Integer::sum));
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("statusCounts", counts);
        List<Lead> sorted = query.sort(filtered.items(), lead -> sortValue(lead, query.sortField()));
        return PageResult.of(sorted, query.page(), query.pageSize(), meta).map(LeadViews::of);
    }

    @Override
    @Transactional
    public LeadResponse changeStatus(String id, JsonNode body, String actorId) {
        ObjectNode fields = LooseJson.object(body);
        Lead lead = findOr404(id);
        JsonNode status = fields.get("status");
        if (status == null || !status.isString() || !STATUSES.contains(status.asString())) {
            throw AppException.validation(List.of(ErrorDetail.of("status", "INVALID", "Trạng thái không hợp lệ")));
        }
        if (!status.asString().equals(lead.getStatus())) changeStatus(lead, status.asString(), actorId, "UPDATE_STATUS");
        return LeadViews.of(lead);
    }

    @Override
    @Transactional
    public LeadBulkResponse bulkStatus(JsonNode body, String actorId) {
        ObjectNode fields = LooseJson.object(body);
        List<String> ids = LooseJson.ids(fields);
        JsonNode status = fields.get("status");
        if (status == null || !status.isString() || !Enums.LEAD_BULK_STATUSES.contains(status.asString())) {
            throw AppException.validation(List.of(ErrorDetail.of("status", "INVALID", "Chỉ chuyển hàng loạt sang Đã gọi, Hẹn test hoặc Đã đăng ký")));
        }
        List<Lead> leads = ids.stream().map(this::findLive).filter(Objects::nonNull).toList();
        UndoTicket ticket = undo.remember(NAME, leads.stream().map(lead -> {
            Map<String, Object> values = new LinkedHashMap<>();
            values.put("status", lead.getStatus());
            values.put("statusChangedAt", lead.getStatusChangedAt());
            return new UndoSnapshot(lead.getId(), values);
        }).toList());
        for (Lead lead : leads) if (!status.asString().equals(lead.getStatus())) changeStatus(lead, status.asString(), actorId, "BULK_STATUS");
        return bulkResult(ids, leads, ticket);
    }

    @Override
    @Transactional
    public LeadDeletedResponse delete(String id, String actorId) {
        Lead lead = findOr404(id);
        LeadResponse before = LeadViews.of(lead);
        EntityAudit.softDeleted(lead, actorId, now());
        repository.save(lead);
        audit.record(actorId, "DELETE", NAME, lead.getId(), before, LeadViews.of(lead));
        return new LeadDeletedResponse(lead.getId());
    }

    @Override
    @Transactional
    public LeadBulkResponse bulkDelete(JsonNode body, String actorId) {
        List<String> ids = LooseJson.ids(LooseJson.object(body));
        List<Lead> leads = ids.stream().map(this::findLive).filter(Objects::nonNull).toList();
        UndoTicket ticket = undo.remember(NAME, leads.stream().map(lead -> {
            Map<String, Object> values = new LinkedHashMap<>();
            values.put("deletedAt", lead.getDeletedAt());
            return new UndoSnapshot(lead.getId(), values);
        }).toList());
        Instant at = now();
        for (Lead lead : leads) {
            EntityAudit.softDeleted(lead, actorId, at);
            repository.save(lead);
            audit.record(actorId, "BULK_DELETE", NAME, lead.getId(), null, null);
        }
        return bulkResult(ids, leads, ticket);
    }

    @Override
    @Transactional(readOnly = true)
    public List<List<?>> exportRows(JsonNode body) {
        ObjectNode fields = LooseJson.object(body);
        JsonNode ids = fields.get("ids");
        List<Lead> leads;
        if (ids != null && ids.isArray() && !ids.isEmpty()) {
            leads = LooseJson.strings(ids).stream().map(this::findLive).filter(Objects::nonNull).toList();
        } else {
            ListQuery newestFirst = new ListQuery(1, 10, "createdAt", true, "");
            leads = newestFirst.sort(filtered(LooseJson.truthyParams(fields.get("filter"))).items(), Lead::getCreatedAt);
        }
        List<List<?>> rows = new ArrayList<>();
        for (Lead lead : leads) {
            rows.add(List.of(nn(lead.getFullName()), nn(lead.getPhoneNumber()), nn(lead.getProgramName()),
                    Enums.labelOf(Enums.LEAD_STATUS, lead.getStatus()), lead.getCreatedAt() == null ? "" : TIME_VN.format(lead.getCreatedAt())));
        }
        return rows;
    }

    @Override
    @Transactional(readOnly = true)
    public LeadStats stats(Instant weekStart, Instant previousWeekStart) {
        List<Lead> leads = live();
        int total = leads.size();
        long weekly = leads.stream().filter(lead -> lead.getCreatedAt() != null && !lead.getCreatedAt().isBefore(weekStart)).count();
        long previous = leads.stream()
                .filter(lead -> lead.getCreatedAt() != null && !lead.getCreatedAt().isBefore(previousWeekStart) && lead.getCreatedAt().isBefore(weekStart))
                .count();
        List<LeadStatusCount> breakdown = new ArrayList<>();
        for (String status : STATUSES) {
            long count = leads.stream().filter(lead -> status.equals(lead.getStatus())).count();
            double rate = total == 0 ? 0 : LooseJson.round(((double) count / total) * 1000) / 1000;
            breakdown.add(new LeadStatusCount(status, count, LooseJson.jsonNumber(rate)));
        }
        Number changeRate = previous == 0 ? null : LooseJson.jsonNumber(LooseJson.round(((double) (weekly - previous) / previous) * 100) / 100);
        List<LeadResponse> recent = new ListQuery(1, 5, "createdAt", true, "").sort(leads, Lead::getCreatedAt).stream()
                .limit(5).map(LeadViews::of).toList();
        long newLeads = leads.stream().filter(lead -> "NEW".equals(lead.getStatus())).count();
        return new LeadStats(newLeads, weekly, changeRate, breakdown, recent);
    }

    /* -------------------------------------------------------------- helpers */

    private record Filtered(List<Lead> items, List<Lead> matching) {
    }

    /** Leads of a list filter: {@code status} (or all) and {@code keyword} in name, phone, goal and source. */
    private Filtered filtered(Map<String, String> params) {
        String keyword = Slugs.searchable(params.getOrDefault("keyword", ""));
        List<Lead> matching = live().stream()
                .filter(lead -> keyword.isEmpty()
                        || Slugs.searchable(lead.getFullName() + " " + lead.getPhoneNumber() + " " + lead.getGoal() + " " + lead.getSource()).contains(keyword))
                .toList();
        String status = params.get("status");
        List<Lead> items = status != null && STATUSES.contains(status) ? matching.stream().filter(lead -> status.equals(lead.getStatus())).toList() : matching;
        return new Filtered(items, matching);
    }

    /** BR-01, BR-02 */
    private Lead build(ObjectNode body) {
        List<ErrorDetail> errors = new ArrayList<>();
        String fullName = LooseJson.text(body.get("fullName"), 100);
        String phoneNumber = SPACES.matcher(LooseJson.string(body.get("phoneNumber"))).replaceAll("");
        String programName = LooseJson.text(body.get("programName"), 100);
        String goal = LooseJson.text(body.get("goal"), 255);
        if (fullName.isEmpty()) errors.add(ErrorDetail.of("fullName", "REQUIRED", "Vui lòng nhập họ và tên."));
        if (phoneNumber.isEmpty()) errors.add(ErrorDetail.of("phoneNumber", "REQUIRED", "Vui lòng nhập số điện thoại."));
        else if (!PHONE.matcher(phoneNumber).matches()) errors.add(ErrorDetail.of("phoneNumber", "INVALID_PHONE_NUMBER", "Số điện thoại gồm 10 số, bắt đầu bằng 0"));
        if (programName.isEmpty()) errors.add(ErrorDetail.of("programName", "REQUIRED", "Vui lòng chọn chương trình quan tâm."));
        if (goal.isEmpty()) errors.add(ErrorDetail.of("goal", "REQUIRED", "Vui lòng nhập mục tiêu học tập."));
        // OQ-04: the consultation form does not offer "Trên 6 tháng".
        JsonNode timeframe = body.get("targetTimeframe");
        String targetTimeframe = timeframe != null && timeframe.isString() && Enums.TIMEFRAME.containsKey(timeframe.asString())
                && !"OVER_6_MONTHS".equals(timeframe.asString()) ? timeframe.asString() : "UNDECIDED";
        JsonNode programId = body.get("programId");
        String course = programId != null && programId.isString() && courses.existsLive(programId.asString()) ? programId.asString() : null;
        if (!errors.isEmpty()) throw AppException.validation(errors);
        Lead lead = new Lead();
        lead.setFullName(fullName);
        lead.setPhoneNumber(phoneNumber);
        lead.setProgramName(programName);
        lead.setProgramId(course);
        lead.setGoal(goal);
        lead.setTargetTimeframe(targetTimeframe);
        String source = LooseJson.text(body.get("source"), 255);
        lead.setSource(source.isEmpty() ? "Website" : source);
        lead.setStatus("NEW");
        lead.setStatusChangedAt(null);
        return lead;
    }

    /** One status change: the lead, a history row and an audit entry. */
    private void changeStatus(Lead lead, String status, String actorId, String action) {
        LeadResponse before = LeadViews.of(lead);
        Instant at = now();
        lead.setStatus(status);
        lead.setStatusChangedAt(at);
        EntityAudit.touched(lead, actorId, at);
        repository.save(lead);
        LeadStatusHistory history = new LeadStatusHistory();
        history.setLeadId(lead.getId());
        history.setFromStatus(before.status());
        history.setToStatus(status);
        history.setChangedBy(actorId);
        history.setChangedAt(at);
        histories.save(EntityAudit.created(history, actorId, at));
        audit.record(actorId, action, NAME, lead.getId(), before, LeadViews.of(lead));
    }

    private static LeadBulkResponse bulkResult(List<String> ids, List<Lead> leads, UndoTicket ticket) {
        Set<String> affected = new LinkedHashSet<>(leads.stream().map(Lead::getId).toList());
        List<String> skipped = ids.stream().filter(id -> !affected.contains(id)).toList();
        return new LeadBulkResponse(List.copyOf(affected), skipped, ticket.undoToken(), ticket.undoExpiresAt());
    }

    private List<Lead> live() {
        return repository.findByDeletedAtIsNullOrderBySeqAsc();
    }

    private Lead findLive(String id) {
        return id == null ? null : repository.findByIdAndDeletedAtIsNull(id).orElse(null);
    }

    private Lead findOr404(String id) {
        return repository.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> new AppException(ErrorCode.LEAD_NOT_FOUND));
    }

    /** The value of a stored field as the original API sorted it ({@code item[field]}). */
    private static Object sortValue(Lead lead, String field) {
        return switch (field) {
            case "id" -> lead.getId();
            case "fullName" -> lead.getFullName();
            case "phoneNumber" -> lead.getPhoneNumber();
            case "programName" -> lead.getProgramName();
            case "programId" -> lead.getProgramId();
            case "goal" -> lead.getGoal();
            case "targetTimeframe" -> lead.getTargetTimeframe();
            case "source" -> lead.getSource();
            case "status" -> lead.getStatus();
            case "statusChangedAt" -> lead.getStatusChangedAt();
            case "createdAt" -> lead.getCreatedAt();
            case "createdBy" -> lead.getCreatedBy();
            case "updatedAt" -> lead.getUpdatedAt();
            case "updatedBy" -> lead.getUpdatedBy();
            default -> null;
        };
    }

    private static String nn(String value) {
        return value == null ? "" : value;
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MILLIS);
    }
}
