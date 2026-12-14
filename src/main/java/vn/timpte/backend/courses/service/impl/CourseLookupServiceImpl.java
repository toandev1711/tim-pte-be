package vn.timpte.backend.courses.service.impl;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.timpte.backend.courses.dto.CourseSummary;
import vn.timpte.backend.courses.repository.CourseRepository;
import vn.timpte.backend.courses.service.CourseLookupService;

@Service
public class CourseLookupServiceImpl implements CourseLookupService {

    private final CourseRepository repository;

    public CourseLookupServiceImpl(CourseRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CourseSummary> findLive(String id) {
        return id == null ? Optional.empty() : repository.findByIdAndDeletedAtIsNull(id).map(CourseViews::summary);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsLive(String id) {
        return id != null && repository.existsByIdAndDeletedAtIsNull(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CourseSummary> findAllLive() {
        return repository.findByDeletedAtIsNullOrderBySeqAsc().stream().map(CourseViews::summary).toList();
    }
}
