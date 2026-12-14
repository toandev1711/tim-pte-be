package vn.timpte.backend.media.seed;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import vn.timpte.backend.common.util.Times;
import vn.timpte.backend.media.entity.MediaFile;
import vn.timpte.backend.media.repository.MediaFileRepository;
import vn.timpte.backend.seed.SeedContributor;

/** Media library records of the seed data (admin.json "mediaFiles"). */
@Component
public class MediaFileSeed implements SeedContributor {

    private final MediaFileRepository repository;
    private final Clock clock;

    public MediaFileSeed(MediaFileRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public Set<String> collections() {
        return Set.of("mediaFiles");
    }

    @Override
    public void seed(String collection, JsonNode value) {
        for (JsonNode item : value) {
            MediaFile media = new MediaFile();
            media.setId(item.path("id").asString());
            media.setFileName(text(item, "fileName"));
            media.setMimeType(text(item, "mimeType"));
            media.setSizeBytes(item.hasNonNull("sizeBytes") ? item.get("sizeBytes").asLong() : null);
            media.setMediaType(text(item, "mediaType"));
            media.setUrl(text(item, "url"));
            media.setWidth(item.hasNonNull("width") ? item.get("width").asInt() : null);
            media.setHeight(item.hasNonNull("height") ? item.get("height").asInt() : null);
            media.setUploadedBy(text(item, "uploadedBy"));
            Instant created = Times.parse(text(item, "createdAt"));
            media.setCreatedAt(created == null ? clock.instant() : created);
            media.setCreatedBy(text(item, "uploadedBy"));
            media.setUpdatedAt(media.getCreatedAt());
            media.setUpdatedBy(text(item, "uploadedBy"));
            repository.save(media);
        }
    }

    private static String text(JsonNode item, String field) {
        JsonNode value = item.get(field);
        return value == null || value.isNull() ? null : value.asString();
    }
}
