package vn.timpte.backend.content.service.impl;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.web.ListQuery;
import vn.timpte.backend.content.entity.ContentDocument;
import vn.timpte.backend.content.repository.ContentDocumentRepository;
import vn.timpte.backend.content.service.ContentProperties;
import vn.timpte.backend.content.service.ContentService;

/**
 * json-server compatible reads: {@code field=value} filters (dotted paths allowed),
 * {@code _sort=a,-b}, {@code _page} + {@code _per_page} (json-server's page object) and
 * {@code _start} / {@code _end} / {@code _limit}.
 */
@Service
public class ContentServiceImpl implements ContentService {

    private final ContentDocumentRepository repository;
    private final ContentProperties properties;
    private final JsonMapper mapper;
    private final Clock clock;

    public ContentServiceImpl(ContentDocumentRepository repository, ContentProperties properties, JsonMapper mapper, Clock clock) {
        this.repository = repository;
        this.properties = properties;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public JsonNode read(String collection, Map<String, String> params) {
        List<ContentDocument> docs = publicDocs(collection);
        if (docs.size() == 1 && docs.getFirst().isSingleton()) return docs.getFirst().getData();
        List<JsonNode> items = new ArrayList<>(docs.stream().map(ContentDocument::getData).toList());
        for (Map.Entry<String, String> filter : params.entrySet()) {
            if (filter.getKey().startsWith("_")) continue;
            items.removeIf(item -> !matches(at(item, filter.getKey()), filter.getValue()));
        }
        String sort = params.get("_sort");
        if (sort != null && !sort.isBlank()) items.sort(comparator(sort));

        if (params.containsKey("_page")) return page(items, parse(params.get("_page"), 1), parse(params.get("_per_page"), 10));
        int start = parse(params.get("_start"), 0);
        int end = params.containsKey("_end") ? parse(params.get("_end"), items.size())
                : params.containsKey("_limit") ? start + parse(params.get("_limit"), items.size()) : items.size();
        ArrayNode out = mapper.createArrayNode();
        items.subList(Math.min(start, items.size()), Math.max(Math.min(start, items.size()), Math.min(end, items.size()))).forEach(out::add);
        return out;
    }

    @Override
    @Transactional(readOnly = true)
    public JsonNode readItem(String collection, String id) {
        return findItem(collection, id).getData();
    }

    @Override
    @Transactional
    public JsonNode create(String collection, JsonNode body) {
        requirePublic(collection);
        if (body == null || !body.isObject()) throw new AppException(ErrorCode.BAD_REQUEST, "Nội dung gửi lên phải là một object JSON.");
        ObjectNode data = ((ObjectNode) body).deepCopy();
        String id = data.hasNonNull("id") ? data.get("id").asString() : UUID.randomUUID().toString().substring(0, 8);
        if (!data.hasNonNull("id")) data.put("id", id);
        ContentDocument doc = new ContentDocument();
        doc.setKey(ContentDocument.keyOf(collection, id));
        doc.setCollection(collection);
        doc.setDocId(id);
        doc.setPosition(repository.maxPosition(collection) + 1);
        doc.setData(data);
        doc.setUpdatedAt(clock.instant());
        return repository.save(doc).getData();
    }

    @Override
    @Transactional
    public JsonNode update(String collection, String id, JsonNode body, boolean merge) {
        if (body == null || !body.isObject()) throw new AppException(ErrorCode.BAD_REQUEST, "Nội dung gửi lên phải là một object JSON.");
        ContentDocument doc;
        if (id == null) {
            List<ContentDocument> docs = publicDocs(collection);
            if (docs.size() != 1 || !docs.getFirst().isSingleton()) throw new AppException(ErrorCode.RESOURCE_NOT_FOUND);
            doc = docs.getFirst();
        } else {
            doc = findItem(collection, id);
        }
        ObjectNode next = merge && doc.getData() instanceof ObjectNode current ? current.deepCopy() : mapper.createObjectNode();
        next.setAll((ObjectNode) body);
        if (id != null) next.set("id", doc.getData().get("id"));
        doc.setData(next);
        doc.setUpdatedAt(clock.instant());
        return repository.save(doc).getData();
    }

    @Override
    @Transactional
    public void delete(String collection, String id) {
        repository.delete(findItem(collection, id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<JsonNode> items(String collection) {
        return repository.findByCollectionOrderByPositionAsc(collection).stream().filter(doc -> !doc.isSingleton()).map(ContentDocument::getData).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<JsonNode> singleton(String collection) {
        return repository.findByCollectionAndDocId(collection, ContentDocument.SINGLETON_ID).map(ContentDocument::getData);
    }

    @Override
    @Transactional
    public void replaceAll(String collection, JsonNode value) {
        repository.deleteAll(repository.findByCollectionOrderByPositionAsc(collection));
        repository.flush();
        List<ContentDocument> docs = new ArrayList<>();
        if (value != null && value.isArray()) {
            int position = 0;
            for (JsonNode item : value) {
                String id = item.hasNonNull("id") ? item.get("id").asString() : String.valueOf(position);
                docs.add(doc(collection, id, false, position++, item));
            }
        } else if (value != null) {
            docs.add(doc(collection, ContentDocument.SINGLETON_ID, true, 0, value));
        }
        repository.saveAll(docs);
    }

    private ContentDocument doc(String collection, String id, boolean singleton, int position, JsonNode data) {
        ContentDocument doc = new ContentDocument();
        doc.setKey(ContentDocument.keyOf(collection, id));
        doc.setCollection(collection);
        doc.setDocId(id);
        doc.setSingleton(singleton);
        doc.setPosition(position);
        doc.setData(data);
        doc.setUpdatedAt(clock.instant());
        return doc;
    }

    private void requirePublic(String collection) {
        if (properties.privateCollections().contains(collection)) throw new AppException(ErrorCode.RESOURCE_NOT_FOUND);
    }

    private List<ContentDocument> publicDocs(String collection) {
        requirePublic(collection);
        List<ContentDocument> docs = repository.findByCollectionOrderByPositionAsc(collection);
        if (docs.isEmpty()) throw new AppException(ErrorCode.RESOURCE_NOT_FOUND);
        return docs;
    }

    private ContentDocument findItem(String collection, String id) {
        requirePublic(collection);
        return repository.findByCollectionAndDocId(collection, id)
                .filter(doc -> !doc.isSingleton())
                .orElseThrow(() -> new AppException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    private ObjectNode page(List<JsonNode> items, int page, int perPage) {
        int size = Math.max(1, perPage);
        int pages = Math.max(1, (int) Math.ceil(items.size() / (double) size));
        int current = Math.min(Math.max(1, page), pages);
        ObjectNode out = mapper.createObjectNode();
        out.put("first", 1);
        if (current > 1) out.put("prev", current - 1); else out.putNull("prev");
        if (current < pages) out.put("next", current + 1); else out.putNull("next");
        out.put("last", pages);
        out.put("pages", pages);
        out.put("items", items.size());
        ArrayNode data = out.putArray("data");
        items.subList(Math.min(items.size(), (current - 1) * size), Math.min(items.size(), current * size)).forEach(data::add);
        return out;
    }

    /** Value at a dotted path ("author.name"), or null. */
    private static JsonNode at(JsonNode item, String path) {
        JsonNode node = item;
        for (String part : path.split("\\.")) {
            if (node == null) return null;
            node = node.get(part);
        }
        return node;
    }

    private static boolean matches(JsonNode value, String expected) {
        if (value == null || value.isNull()) return false;
        if (value.isArray()) {
            for (JsonNode element : value) if (matches(element, expected)) return true;
            return false;
        }
        return value.isValueNode() && value.asString().equals(expected);
    }

    private static Comparator<JsonNode> comparator(String sort) {
        Comparator<JsonNode> result = (a, b) -> 0;
        for (String raw : sort.split(",")) {
            String field = raw.trim();
            boolean desc = field.startsWith("-");
            String name = desc ? field.substring(1) : field;
            Comparator<JsonNode> one = (a, b) -> ListQuery.compareValues(plain(at(a, name)), plain(at(b, name)));
            result = result.thenComparing(desc ? one.reversed() : one);
        }
        return result;
    }

    private static Object plain(JsonNode node) {
        if (node == null || node.isNull()) return null;
        if (node.isNumber()) return node.numberValue();
        return node.asString();
    }

    private static int parse(String value, int fallback) {
        try {
            return value == null ? fallback : Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
