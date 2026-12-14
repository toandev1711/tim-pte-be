package vn.timpte.backend.common.storage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;

@Component
public class LocalFileStorage implements FileStorage {

    private final Path root;

    public LocalFileStorage(@Value("${app.storage.dir:./storage}") String dir) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
    }

    @Override
    public Path save(String folder, String name, byte[] bytes) {
        Path path = resolve(folder, name);
        try {
            Files.createDirectories(path.getParent());
            Files.write(path, bytes);
            return path;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public Path resolve(String folder, String name) {
        Path base = root.resolve(folder).normalize();
        Path path = base.resolve(name).normalize();
        if (!path.startsWith(base) || name.contains("/") || name.contains("\\")) throw new AppException(ErrorCode.MEDIA_NOT_FOUND);
        return path;
    }

    @Override
    public boolean exists(String folder, String name) {
        try {
            return Files.isRegularFile(resolve(folder, name));
        } catch (AppException e) {
            return false;
        }
    }

    @Override
    public ResponseEntity<Resource> serve(Path path, String contentType, String cacheControl) {
        if (!Files.isRegularFile(path)) throw new AppException(ErrorCode.MEDIA_NOT_FOUND);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .header(HttpHeaders.CACHE_CONTROL, cacheControl)
                .body(new FileSystemResource(path));
    }
}
