package vn.timpte.backend.common.storage;

import java.nio.file.Path;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;

/**
 * Files on disk (uploaded media, learners' recordings) under {@code app.storage.dir}, in one
 * folder per kind ("uploads", "recordings").
 */
public interface FileStorage {

    /** Writes {@code bytes} as {@code folder/name} (folders are created) and returns its path. */
    Path save(String folder, String name, byte[] bytes);

    /** The path of {@code folder/name}; refuses names that would leave the folder. */
    Path resolve(String folder, String name);

    boolean exists(String folder, String name);

    /**
     * The file as a download / stream. Range requests (audio seeking) get 206 partial content
     * automatically.
     */
    ResponseEntity<Resource> serve(Path path, String contentType, String cacheControl);
}
