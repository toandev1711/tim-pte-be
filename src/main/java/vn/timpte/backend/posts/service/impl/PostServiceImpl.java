package vn.timpte.backend.posts.service.impl;

import static vn.timpte.backend.posts.service.impl.PostRecords.DRAFT;
import static vn.timpte.backend.posts.service.impl.PostRecords.ENTITY;
import static vn.timpte.backend.posts.service.impl.PostRecords.PUBLISHED;
import static vn.timpte.backend.posts.service.impl.PostRecords.SCHEDULED;
import static vn.timpte.backend.posts.service.impl.PostRecords.effectiveStatus;
import static vn.timpte.backend.posts.service.impl.PostRecords.snapshot;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import vn.timpte.backend.audit.service.AuditService;
import vn.timpte.backend.common.enums.Enums;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.exception.ErrorDetail;
import vn.timpte.backend.common.html.HtmlContent;
import vn.timpte.backend.common.html.OutlineItem;
import vn.timpte.backend.common.persistence.EntityAudit;
import vn.timpte.backend.common.response.PageResult;
import vn.timpte.backend.common.util.Slugs;
import vn.timpte.backend.common.util.Texts;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.common.web.ListQuery;
import vn.timpte.backend.content.service.ContentService;
import vn.timpte.backend.posts.dto.BulkActionResponse;
import vn.timpte.backend.posts.dto.PostAdminResponse;
import vn.timpte.backend.posts.dto.PostExport;
import vn.timpte.backend.posts.dto.PostIdResponse;
import vn.timpte.backend.posts.dto.PostPublicCard;
import vn.timpte.backend.posts.dto.PostPublicDetail;
import vn.timpte.backend.posts.dto.PostViewCountResponse;
import vn.timpte.backend.posts.dto.PublishCheck;
import vn.timpte.backend.posts.entity.Post;
import vn.timpte.backend.posts.repository.PostRepository;
import vn.timpte.backend.posts.service.PostService;
import vn.timpte.backend.posts.service.ScheduledPostPublisher;
import vn.timpte.backend.security.AdminPrincipal;
import vn.timpte.backend.undo.dto.UndoSnapshot;
import vn.timpte.backend.undo.dto.UndoTicket;
import vn.timpte.backend.undo.service.UndoService;

@Service
public class PostServiceImpl implements PostService {

    /** Cover of a post published without one (§6.8 "ảnh mặc định khi đăng"); same file as the admin preview. */
    public static final String DEFAULT_COVER_IMAGE = "/assets/news/hero-classroom.webp";

    private static final List<String> CSV_HEADER = List.of("Tiêu đề", "Chuyên mục", "Trạng thái", "Ngày đăng", "Tác giả");
    private static final DateTimeFormatter DATE_VN = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));
    /** The date-time strings JavaScript's Date.parse reads as ISO 8601 (V8's lenient variant). */
    private static final Pattern ISO_DATE = Pattern.compile(
            "^([+-]\\d{6}|\\d{4})(?:-(\\d{2})(?:-(\\d{2}))?)?(?:[Tt ](\\d{2}):(\\d{2})(?::(\\d{2})(?:\\.(\\d+))?)?)?([Zz]|[+-]\\d{2}:?\\d{2})?$");

    private final PostRepository repository;
    private final ContentService content;
    private final HtmlContent html;
    private final AuditService audit;
    private final UndoService undo;
    private final ScheduledPostPublisher publisher;
    private final JsonMapper mapper;
    private final Clock clock;

    public PostServiceImpl(PostRepository repository, ContentService content, HtmlContent html, AuditService audit, UndoService undo,
                           ScheduledPostPublisher publisher, JsonMapper mapper, Clock clock) {
        this.repository = repository;
        this.content = content;
        this.html = html;
        this.audit = audit;
        this.undo = undo;
        this.publisher = publisher;
        this.mapper = mapper;
        this.clock = clock;
    }

    /* ------------------------------------------------------------------ admin */

    @Override
    @Transactional(readOnly = true)
    public PageResult<PostAdminResponse> adminList(Map<String, String> params) {
        publisher.publishDue(false);
        ListQuery query = ListQuery.from(params, "createdAt:desc");
        Instant now = PostRecords.now(clock);
        Filtered filtered = filtered(params, now);
        Map<String, Object> statusCounts = new LinkedHashMap<>();
        statusCounts.put("ALL", filtered.inCategory().size());
        Enums.POST_STATUS.keySet().forEach(status -> statusCounts.put(status, 0));
        for (Post post : filtered.inCategory()) statusCounts.merge(effectiveStatus(post, now), 1, (a, b) -> (Integer) a + (Integer) b);
        List<Post> sorted = query.sort(filtered.items(), post -> storedValue(post, query.sortField()));
        return PageResult.of(sorted, query.page(), query.pageSize(), Map.of("statusCounts", statusCounts)).map(post -> toAdmin(post, now));
    }

    @Override
    @Transactional(readOnly = true)
    public PostAdminResponse adminGet(String id) {
        publisher.publishDue(false);
        return toAdmin(findOr404(id), PostRecords.now(clock));
    }

    /**
     * BR-40: category and title are required; the topic must belong to the category. BR-41: a
     * scheduled post needs a future time (422 SCHEDULE_IN_PAST). BR-43: the body is sanitised.
     * BR-45: a featured post goes last of its category's featured posts. BR-46: the slug follows
     * the title until the post is first published. BR-42: reading time from the body.
     */
    @Override
    @Transactional
    public PostAdminResponse create(JsonNode body, AdminPrincipal user) {
        Instant now = PostRecords.now(clock);
        Post post = new Post();
        build(body, null, post, user, now);
        EntityAudit.created(post, user.id(), now);
        post.setListSeq(repository.maxListSeq() + 1);
        repository.save(post);
        audit.record(user.id(), "CREATE", ENTITY, post.getId(), null, snapshot(post));
        return toAdmin(post, now);
    }

    /** Same rules as {@link #create}; id, creation stamps and view count are kept. */
    @Override
    @Transactional
    public PostAdminResponse update(String id, JsonNode body, AdminPrincipal user) {
        Post post = findOr404(id);
        Map<String, Object> before = snapshot(post);
        Instant now = PostRecords.now(clock);
        build(body, post, post, user, now);
        EntityAudit.touched(post, user.id(), now);
        audit.record(user.id(), "UPDATE", ENTITY, post.getId(), before, snapshot(post));
        return toAdmin(post, now);
    }

    /** Only PUBLISHED (keeps the first publication date) or DRAFT; any schedule is cleared. BR-93: undo. */
    @Override
    @Transactional
    public BulkActionResponse bulkStatus(JsonNode body, String actorId) {
        List<String> ids = idsOf(body);
        JsonNode statusNode = body.get("status");
        String status = statusNode != null && statusNode.isString() ? statusNode.asString() : null;
        if (!PUBLISHED.equals(status) && !DRAFT.equals(status)) {
            throw AppException.validation(List.of(ErrorDetail.of("status", "INVALID", "Trạng thái không hợp lệ")));
        }
        List<Post> posts = livePosts(ids);
        UndoTicket ticket = undo.remember(ENTITY, posts.stream().map(post -> undoSnapshot(post, "status", "publishedAt", "scheduledAt")).toList());
        Instant now = PostRecords.now(clock);
        for (Post post : posts) {
            Map<String, Object> before = snapshot(post);
            post.setStatus(status);
            if (PUBLISHED.equals(status) && post.getPublishedAt() == null) post.setPublishedAt(now);
            post.setScheduledAt(null);
            EntityAudit.touched(post, actorId, now);
            audit.record(actorId, "BULK_STATUS", ENTITY, post.getId(), before, snapshot(post));
        }
        return bulkResult(ids, posts, ticket);
    }

    /** BR-92: soft delete. */
    @Override
    @Transactional
    public PostIdResponse delete(String id, String actorId) {
        Post post = findOr404(id);
        Map<String, Object> before = snapshot(post);
        EntityAudit.softDeleted(post, actorId, PostRecords.now(clock));
        audit.record(actorId, "DELETE", ENTITY, post.getId(), before, snapshot(post));
        return new PostIdResponse(post.getId());
    }

    /** BR-92 + BR-93: soft delete of several posts, with undo. */
    @Override
    @Transactional
    public BulkActionResponse bulkDelete(JsonNode body, String actorId) {
        List<String> ids = idsOf(body);
        List<Post> posts = livePosts(ids);
        UndoTicket ticket = undo.remember(ENTITY, posts.stream().map(post -> undoSnapshot(post, "deletedAt")).toList());
        Instant now = PostRecords.now(clock);
        for (Post post : posts) {
            EntityAudit.softDeleted(post, actorId, now);
            audit.record(actorId, "BULK_DELETE", ENTITY, post.getId(), null, null);
        }
        return bulkResult(ids, posts, ticket);
    }

    /** BR-95: selected {@code ids} in their order, or the list's {@code filter} newest first. */
    @Override
    @Transactional(readOnly = true)
    public PostExport export(JsonNode body) {
        Instant now = PostRecords.now(clock);
        JsonNode ids = body.get("ids");
        List<Post> posts;
        if (ids != null && ids.isArray() && !ids.isEmpty()) {
            posts = new ArrayList<>();
            for (JsonNode id : ids) {
                if (id.isString()) repository.findByIdAndDeletedAtIsNull(id.asString()).ifPresent(posts::add);
            }
        } else {
            Map<String, String> filter = new LinkedHashMap<>();
            JsonNode given = body.get("filter");
            if (given != null && given.isObject()) {
                for (Map.Entry<String, JsonNode> entry : given.properties()) {
                    String value = jsString(entry.getValue());
                    if (value != null && truthy(entry.getValue()) && !filter.containsKey(entry.getKey())) filter.put(entry.getKey(), value);
                }
            }
            posts = new ListQuery(1, 10, "createdAt", true, "").sort(filtered(filter, now).items(), post -> Times.iso(post.getCreatedAt()));
        }
        List<List<?>> rows = posts.stream().<List<?>>map(post -> List.of(
                nullToEmpty(post.getTitle()),
                Enums.labelOf(Enums.POST_CATEGORY, post.getCategory()),
                Enums.labelOf(Enums.POST_STATUS, effectiveStatus(post, now)),
                post.getPublishedAt() == null ? "" : DATE_VN.format(post.getPublishedAt()),
                nullToEmpty(post.getAuthorName()))).toList();
        return new PostExport("bai-viet.csv", CSV_HEADER, rows);
    }

    /* ------------------------------------------------------------------ public */

    @Override
    @Transactional(readOnly = true)
    public PageResult<PostPublicCard> publicList(Map<String, String> params) {
        publisher.publishDue(false);
        ListQuery query = ListQuery.from(params, "publishedAt:desc");
        Instant now = PostRecords.now(clock);
        String category = params.get("category");
        String topic = params.get("topic");
        boolean featuredOnly = "true".equals(params.get("isFeatured"));
        String excludeId = params.get("excludeId");
        List<Post> items = repository.findAllByOrderByListSeqAsc().stream()
                .filter(post -> isPublic(post, now))
                .filter(post -> isBlank(category) || category.equals(post.getCategory()))
                .filter(post -> isBlank(topic) || topic.equals(post.getTopic()))
                .filter(post -> !featuredOnly || Boolean.TRUE.equals(post.getIsFeatured()))
                .filter(post -> isBlank(excludeId) || !excludeId.equals(post.getId()))
                .toList();
        List<Post> sorted = query.sort(items, post -> publicValue(post, query.sortField()));
        return PageResult.of(sorted, query.page(), query.pageSize()).map(this::toPublicCard);
    }

    @Override
    @Transactional(readOnly = true)
    public PostPublicDetail publicGet(String key) {
        publisher.publishDue(false);
        Instant now = PostRecords.now(clock);
        return repository.findAllByOrderByListSeqAsc().stream()
                .filter(post -> isPublic(post, now) && (Objects.equals(post.getSlug(), key) || Objects.equals(post.getId(), key)))
                .findFirst()
                .map(this::toPublicDetail)
                .orElseThrow(() -> new AppException(ErrorCode.POST_NOT_FOUND));
    }

    @Override
    @Transactional
    public PostViewCountResponse addView(String id) {
        Instant now = PostRecords.now(clock);
        Post post = repository.findById(id).filter(item -> isPublic(item, now)).orElseThrow(() -> new AppException(ErrorCode.POST_NOT_FOUND));
        post.setViewCount((post.getViewCount() == null ? 0 : post.getViewCount()) + 1);
        return new PostViewCountResponse(post.getViewCount());
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> stats() {
        publisher.publishDue(false);
        Instant now = PostRecords.now(clock);
        List<Post> posts = repository.findByDeletedAtIsNullOrderByListSeqAsc();
        long published = posts.stream().filter(post -> PUBLISHED.equals(effectiveStatus(post, now))).count();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("publishedPostCount", (int) published);
        out.put("unpublishedPostCount", posts.size() - (int) published);
        return out;
    }

    /* ------------------------------------------------------------------ building a post */

    /**
     * Validates {@code body} and writes the stored fields of the post into {@code target}
     * ({@code current} is the post being edited, null on creation). Nothing is written when the
     * body is invalid.
     */
    private void build(JsonNode body, Post current, Post target, AdminPrincipal user, Instant now) {
        List<ErrorDetail> errors = new ArrayList<>();
        JsonNode categoryNode = body.get("category");
        String category = categoryNode == null || categoryNode.isNull() ? (current == null ? null : current.getCategory())
                : categoryNode.isString() ? categoryNode.asString() : null;
        boolean categoryValid = category != null && Enums.POST_CATEGORY.containsKey(category);
        if (!categoryValid) errors.add(ErrorDetail.of("category", "REQUIRED", "Vui lòng chọn chuyên mục"));
        String title = cut(Texts.text(body, "title"), 200);
        if (title.isEmpty()) errors.add(ErrorDetail.of("title", "REQUIRED", "Vui lòng nhập tiêu đề"));
        String topic = blankToNull(Texts.text(body, "topic"));
        if (topic != null && categoryValid && !topicsOf(category).contains(topic)) {
            errors.add(ErrorDetail.of("topic", "INVALID", "Chủ đề không thuộc chuyên mục đã chọn"));
        }
        JsonNode statusNode = body.get("status");
        String status = statusNode != null && statusNode.isString() && Enums.POST_STATUS.containsKey(statusNode.asString()) ? statusNode.asString() : DRAFT;
        Instant scheduledAt = null;
        if (SCHEDULED.equals(status)) {
            JsonNode scheduledNode = body.get("scheduledAt");
            Long time = scheduledNode != null && scheduledNode.isString() ? parseJsDate(scheduledNode.asString()) : null;
            if (time == null) {
                errors.add(ErrorDetail.of("scheduledAt", "REQUIRED", "Vui lòng chọn thời điểm đăng"));
            } else if (time <= now.toEpochMilli()) {
                throw new AppException(ErrorCode.SCHEDULE_IN_PAST, "Thời điểm lên lịch phải ở tương lai", List.of(ErrorDetail.of("scheduledAt", "SCHEDULE_IN_PAST")));
            } else {
                scheduledAt = Instant.ofEpochMilli(time);
            }
        }
        String coverVideoUrl = blankToNull(Texts.text(body, "coverVideoUrl"));
        if (coverVideoUrl != null && !html.isCoverVideoUrl(coverVideoUrl)) {
            errors.add(ErrorDetail.of("coverVideoUrl", "INVALID", "Video phải là link YouTube hoặc tệp .mp4"));
        }
        if (!errors.isEmpty()) throw AppException.validation(errors);

        JsonNode bodyNode = body.get("bodyHtml");
        String bodyHtml = html.sanitizeBody(bodyNode != null && bodyNode.isString() ? bodyNode.asString() : null);
        boolean isFeatured = truthy(body.get("isFeatured"));
        int featuredOrder = 0;
        if (isFeatured) {
            Integer kept = current != null && Boolean.TRUE.equals(current.getIsFeatured()) && current.getFeaturedOrder() != null
                    && current.getFeaturedOrder() != 0 && category.equals(current.getCategory()) ? current.getFeaturedOrder() : null;
            if (kept == null) {
                String currentId = current == null ? null : current.getId();
                int max = 0;
                for (Post other : repository.findByDeletedAtIsNullOrderByListSeqAsc()) {
                    if (Boolean.TRUE.equals(other.getIsFeatured()) && category.equals(other.getCategory()) && !other.getId().equals(currentId)) {
                        max = Math.max(max, other.getFeaturedOrder() == null ? 0 : other.getFeaturedOrder());
                    }
                }
                kept = max + 1;
            }
            featuredOrder = kept;
        }
        Instant currentPublishedAt = current == null ? null : current.getPublishedAt();
        Instant publishedAt = PUBLISHED.equals(status) && currentPublishedAt == null ? now : currentPublishedAt;
        // The URL follows the title until the post is first published, then stays put.
        String slug = currentPublishedAt != null ? current.getSlug() : uniqueSlug(title, current == null ? null : current.getId());
        String authorName = cut(Texts.text(body, "authorName"), 100);
        if (authorName.isEmpty()) authorName = current != null && !isBlankOrNull(current.getAuthorName()) ? current.getAuthorName() : user.fullName();
        Integer viewCount = current == null || current.getViewCount() == null ? 0 : current.getViewCount();

        target.setSlug(slug);
        target.setCategory(category);
        target.setTopic(topic);
        target.setTitle(title);
        target.setExcerpt(cut(Texts.text(body, "excerpt"), 500));
        target.setBodyHtml(bodyHtml);
        target.setCoverImageUrl(blankToNull(Texts.text(body, "coverImageUrl")));
        target.setCoverVideoUrl(coverVideoUrl);
        target.setAuthorName(authorName);
        target.setIsFeatured(isFeatured);
        target.setFeaturedOrder(featuredOrder);
        target.setStatus(status);
        target.setPublishedAt(publishedAt);
        target.setScheduledAt(scheduledAt);
        target.setMetaTitle(cut(Texts.text(body, "metaTitle"), 120));
        target.setMetaDescription(cut(Texts.text(body, "metaDescription"), 300));
        target.setReadingMinutes(html.readingMinutes(bodyHtml));
        target.setViewCount(viewCount);
        target.setMediaItems(mediaItemsOf(body.get("mediaItems")));
    }

    /** Media of the post: items with a known type and a URL, numbered in order. */
    private ArrayNode mediaItemsOf(JsonNode items) {
        ArrayNode out = mapper.createArrayNode();
        if (items == null || !items.isArray()) return out;
        int index = 0;
        for (JsonNode item : items) {
            if (!item.isObject()) continue;
            JsonNode type = item.get("type");
            if (type == null || !type.isString() || !Enums.MEDIA_TYPE.containsKey(type.asString())) continue;
            String url = Texts.text(item, "url");
            if (url.isEmpty()) continue;
            index++;
            ObjectNode media = out.addObject();
            String id = Texts.text(item, "id");
            media.put("id", id.isEmpty() ? "m" + index : id);
            media.put("type", type.asString());
            media.put("fileName", Texts.text(item, "fileName"));
            media.put("url", url);
            media.put("sortOrder", index);
        }
        return out;
    }

    /** BR-46: unique among live posts (the post itself excluded). */
    private String uniqueSlug(String title, String excludeId) {
        Set<String> taken = new HashSet<>();
        for (Post post : repository.findByDeletedAtIsNullOrderByListSeqAsc()) {
            if (!post.getId().equals(excludeId) && post.getSlug() != null) taken.add(post.getSlug());
        }
        return Slugs.unique(title, taken);
    }

    private List<String> topicsOf(String category) {
        List<String> out = new ArrayList<>();
        for (JsonNode item : content.items("postCategories")) {
            if (!category.equals(item.path("id").asString(null))) continue;
            JsonNode topics = item.get("topics");
            if (topics != null && topics.isArray()) topics.forEach(topic -> out.add(topic.path("slug").asString(null)));
            break;
        }
        return out;
    }

    /* ------------------------------------------------------------------ lists */

    private record Filtered(List<Post> items, List<Post> inCategory) {
    }

    /** FN-06: the category (required), the keyword (title) and the effective status. */
    private Filtered filtered(Map<String, String> params, Instant now) {
        String category = params.get("category");
        if (category == null || !Enums.POST_CATEGORY.containsKey(category)) {
            throw AppException.validation(List.of(ErrorDetail.of("category", "REQUIRED", "Thiếu chuyên mục")));
        }
        String keyword = Slugs.searchable(params.getOrDefault("keyword", ""));
        List<Post> inCategory = repository.findByDeletedAtIsNullOrderByListSeqAsc().stream()
                .filter(post -> category.equals(post.getCategory()) && (keyword.isEmpty() || Slugs.searchable(post.getTitle()).contains(keyword)))
                .toList();
        String status = params.get("status");
        List<Post> items = !isBlank(status) && Enums.POST_STATUS.containsKey(status)
                ? inCategory.stream().filter(post -> status.equals(effectiveStatus(post, now))).toList()
                : inCategory;
        return new Filtered(items, inCategory);
    }

    /** The value a list sorts a stored post by (unknown fields sort as ""). */
    private Object storedValue(Post post, String field) {
        return switch (field) {
            case "id" -> post.getId();
            case "slug" -> post.getSlug();
            case "category" -> post.getCategory();
            case "topic" -> post.getTopic();
            case "title" -> post.getTitle();
            case "excerpt" -> post.getExcerpt();
            case "bodyHtml" -> post.getBodyHtml();
            case "coverImageUrl" -> post.getCoverImageUrl();
            case "coverVideoUrl" -> post.getCoverVideoUrl();
            case "authorName" -> post.getAuthorName();
            case "isFeatured" -> post.getIsFeatured();
            case "featuredOrder" -> post.getFeaturedOrder();
            case "status" -> post.getStatus();
            case "publishedAt" -> Times.iso(post.getPublishedAt());
            case "scheduledAt" -> Times.iso(post.getScheduledAt());
            case "metaTitle" -> post.getMetaTitle();
            case "metaDescription" -> post.getMetaDescription();
            case "readingMinutes" -> post.getReadingMinutes();
            case "viewCount" -> post.getViewCount();
            case "mediaItems" -> jsArrayText(post.getMediaItems() == null ? 0 : post.getMediaItems().size());
            case "createdAt" -> Times.iso(post.getCreatedAt());
            case "createdBy" -> post.getCreatedBy();
            case "updatedAt" -> Times.iso(post.getUpdatedAt());
            case "updatedBy" -> post.getUpdatedBy();
            case "deletedAt" -> Times.iso(post.getDeletedAt());
            default -> null;
        };
    }

    /** The value the website's list sorts a post by: the fields of its public form. */
    private Object publicValue(Post post, String field) {
        return switch (field) {
            case "id", "slug", "category", "topic", "title", "excerpt", "bodyHtml", "coverVideoUrl", "authorName", "isFeatured",
                 "featuredOrder", "metaTitle", "metaDescription", "readingMinutes", "viewCount" -> storedValue(post, field);
            case "coverImageUrl" -> coverOf(post);
            case "publishedAt" -> Times.iso(publicDate(post));
            case "outline" -> jsArrayText(html.outline(post.getBodyHtml()).size());
            default -> null;
        };
    }

    /** JavaScript's String(array) of {@code size} objects: "" or "[object Object],…". */
    private static String jsArrayText(int size) {
        return String.join(",", java.util.Collections.nCopies(size, "[object Object]"));
    }

    /* ------------------------------------------------------------------ views */

    /** BR-44: warnings only. */
    private List<PublishCheck> checklist(Post post) {
        String title = nullToEmpty(post.getTitle());
        String metaTitle = !isBlankOrNull(post.getMetaTitle()) ? post.getMetaTitle() : title;
        String metaDescription = !isBlankOrNull(post.getMetaDescription()) ? post.getMetaDescription() : nullToEmpty(post.getExcerpt());
        Map<String, Boolean> passed = Map.of(
                "HAS_TITLE", !title.isEmpty(),
                "EXCERPT_MIN_40", nullToEmpty(post.getExcerpt()).length() >= 40,
                "HAS_COVER", !isBlankOrNull(post.getCoverImageUrl()) || !isBlankOrNull(post.getCoverVideoUrl()),
                "BODY_MIN_100_WORDS", html.countWords(post.getBodyHtml()) >= 100,
                "META_TITLE_MAX_60", metaTitle.length() >= 1 && metaTitle.length() <= 60,
                "META_DESCRIPTION_MAX_160", metaDescription.length() >= 1 && metaDescription.length() <= 160);
        return Enums.PUBLISH_CHECK.keySet().stream().map(key -> new PublishCheck(key, passed.get(key))).toList();
    }

    private PostAdminResponse toAdmin(Post post, Instant now) {
        List<PublishCheck> checks = checklist(post);
        return new PostAdminResponse(post.getId(), post.getSlug(), post.getCategory(), post.getTopic(), post.getTitle(), post.getExcerpt(),
                post.getBodyHtml(), post.getCoverImageUrl(), post.getCoverVideoUrl(), post.getAuthorName(), post.getIsFeatured(),
                post.getFeaturedOrder(), post.getStatus(), Times.iso(post.getPublishedAt()), Times.iso(post.getScheduledAt()),
                post.getMetaTitle(), post.getMetaDescription(), post.getReadingMinutes(), post.getViewCount(), post.getMediaItems(),
                Times.iso(post.getCreatedAt()), post.getCreatedBy(), Times.iso(post.getUpdatedAt()), post.getUpdatedBy(),
                Times.iso(post.getDeletedAt()), effectiveStatus(post, now), html.outline(post.getBodyHtml()), checks,
                (int) checks.stream().filter(PublishCheck::passed).count());
    }

    private PostPublicCard toPublicCard(Post post) {
        return new PostPublicCard(post.getId(), post.getSlug(), post.getCategory(), post.getTopic(), post.getTitle(), post.getExcerpt(),
                coverOf(post), post.getCoverVideoUrl(), post.getAuthorName(), post.getIsFeatured(), post.getFeaturedOrder(),
                Times.iso(publicDate(post)), post.getMetaTitle(), post.getMetaDescription(), post.getReadingMinutes(), post.getViewCount());
    }

    private PostPublicDetail toPublicDetail(Post post) {
        List<OutlineItem> outline = html.outline(post.getBodyHtml());
        return new PostPublicDetail(post.getId(), post.getSlug(), post.getCategory(), post.getTopic(), post.getTitle(), post.getExcerpt(),
                post.getBodyHtml(), coverOf(post), post.getCoverVideoUrl(), post.getAuthorName(), post.getIsFeatured(), post.getFeaturedOrder(),
                Times.iso(publicDate(post)), post.getMetaTitle(), post.getMetaDescription(), post.getReadingMinutes(), post.getViewCount(), outline);
    }

    /** §6.8: a post published without a cover image shows the default one. */
    private static String coverOf(Post post) {
        return isBlankOrNull(post.getCoverImageUrl()) ? DEFAULT_COVER_IMAGE : post.getCoverImageUrl();
    }

    /** A scheduled post shown early (BR-41) is dated by its schedule. */
    private static Instant publicDate(Post post) {
        return post.getPublishedAt() != null ? post.getPublishedAt() : post.getScheduledAt();
    }

    private static boolean isPublic(Post post, Instant now) {
        return post.getDeletedAt() == null && PUBLISHED.equals(effectiveStatus(post, now));
    }

    /* ------------------------------------------------------------------ helpers */

    private Post findOr404(String id) {
        return repository.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> new AppException(ErrorCode.POST_NOT_FOUND));
    }

    /** The live posts of {@code ids}, in the order of the ids. */
    private List<Post> livePosts(List<String> ids) {
        List<Post> out = new ArrayList<>();
        for (String id : ids) repository.findByIdAndDeletedAtIsNull(id).ifPresent(out::add);
        return out;
    }

    /** {@code ids} of a bulk request: a non-empty array of strings, without repeats. */
    private static List<String> idsOf(JsonNode body) {
        JsonNode ids = body.get("ids");
        boolean valid = ids != null && ids.isArray() && !ids.isEmpty();
        if (valid) for (JsonNode id : ids) valid &= id.isString();
        if (!valid) throw new AppException(ErrorCode.VALIDATION_FAILED, "Chưa chọn mục nào.", List.of(ErrorDetail.of("ids", "REQUIRED")));
        Set<String> unique = new LinkedHashSet<>();
        ids.forEach(id -> unique.add(id.asString()));
        return List.copyOf(unique);
    }

    private static UndoSnapshot undoSnapshot(Post post, String... fields) {
        Map<String, Function<Post, Object>> getters = Map.of(
                "status", Post::getStatus, "publishedAt", Post::getPublishedAt, "scheduledAt", Post::getScheduledAt, "deletedAt", Post::getDeletedAt);
        Map<String, Object> values = new LinkedHashMap<>();
        for (String field : fields) values.put(field, getters.get(field).apply(post));
        return new UndoSnapshot(post.getId(), values);
    }

    private static BulkActionResponse bulkResult(List<String> ids, List<Post> posts, UndoTicket ticket) {
        List<String> affected = posts.stream().map(Post::getId).distinct().toList();
        List<String> skipped = ids.stream().filter(id -> !affected.contains(id)).toList();
        return new BulkActionResponse(affected, skipped, ticket.undoToken(), ticket.undoExpiresAt());
    }

    /** JavaScript truthiness of a JSON value. */
    private static boolean truthy(JsonNode value) {
        if (value == null || value.isNull() || value.isMissingNode()) return false;
        if (value.isBoolean()) return value.asBoolean();
        if (value.isNumber()) return value.asDouble() != 0 && !Double.isNaN(value.asDouble());
        if (value.isString()) return !value.asString().isEmpty();
        return true;
    }

    /** String(value) of a JSON scalar as a URL parameter; null for objects and arrays. */
    private static String jsString(JsonNode value) {
        if (value.isString()) return value.asString();
        if (value.isBoolean()) return String.valueOf(value.asBoolean());
        if (value.isIntegralNumber()) return value.asString();
        if (value.isNumber()) {
            double number = value.asDouble();
            return number == Math.rint(number) && Math.abs(number) < 1e21 ? String.valueOf((long) number) : String.valueOf(number);
        }
        return null;
    }

    /**
     * {@code Date.parse} of the ISO 8601 forms browsers send (date only = UTC, date-time without
     * offset = server time, V8's tolerances included); null when unreadable.
     */
    static Long parseJsDate(String text) {
        Matcher m = ISO_DATE.matcher(text);
        if (!m.matches()) return null;
        int year = Integer.parseInt(m.group(1).startsWith("+") ? m.group(1).substring(1) : m.group(1));
        if (m.group(1).equals("-000000")) return null;
        int month = m.group(2) == null ? 1 : Integer.parseInt(m.group(2));
        int day = m.group(3) == null ? 1 : Integer.parseInt(m.group(3));
        boolean hasTime = m.group(4) != null;
        int hour = hasTime ? Integer.parseInt(m.group(4)) : 0;
        int minute = hasTime ? Integer.parseInt(m.group(5)) : 0;
        int second = m.group(6) == null ? 0 : Integer.parseInt(m.group(6));
        int millis = m.group(7) == null ? 0 : Integer.parseInt((m.group(7) + "00").substring(0, 3));
        if (month < 1 || month > 12 || day < 1 || day > 31 || minute > 59 || second > 59) return null;
        if (hour > 24 || (hour == 24 && (minute != 0 || second != 0 || millis != 0))) return null;
        if (!hasTime && m.group(8) != null) return null;
        long epochDay = LocalDate.of(year, month, 1).toEpochDay() + day - 1;
        long local = epochDay * 86_400_000L + hour * 3_600_000L + minute * 60_000L + second * 1000L + millis;
        String zone = m.group(8);
        if (!hasTime) return local;
        if (zone == null) {
            LocalDateTime dateTime = LocalDateTime.ofEpochSecond(Math.floorDiv(local, 1000), (int) Math.floorMod(local, 1000) * 1_000_000, java.time.ZoneOffset.UTC);
            return dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
        }
        if (zone.equalsIgnoreCase("z")) return local;
        String digits = zone.substring(1).replace(":", "");
        int offset = Integer.parseInt(digits.substring(0, 2)) * 60 + Integer.parseInt(digits.substring(2));
        if (Integer.parseInt(digits.substring(0, 2)) > 23 || Integer.parseInt(digits.substring(2)) > 59) return null;
        return local - (zone.charAt(0) == '-' ? -1 : 1) * offset * 60_000L;
    }

    private static String cut(String value, int max) {
        return value.length() > max ? value.substring(0, max) : value;
    }

    private static String blankToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isEmpty();
    }

    private static boolean isBlankOrNull(String value) {
        return value == null || value.isEmpty();
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
