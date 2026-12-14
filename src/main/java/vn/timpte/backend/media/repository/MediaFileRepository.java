package vn.timpte.backend.media.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import vn.timpte.backend.media.entity.MediaFile;

public interface MediaFileRepository extends JpaRepository<MediaFile, String> {
}
