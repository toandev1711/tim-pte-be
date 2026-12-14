package vn.timpte.backend.courses.service.impl;

import java.util.Map;
import org.springframework.stereotype.Component;
import vn.timpte.backend.admin.service.LookupContributor;
import vn.timpte.backend.courses.service.CourseLookupService;

/** {@code lookups.courses}: every live course as {id, slug, name, courseGroup, programLine, isHidden}, for the admin pickers. */
@Component
public class CourseLookupContributor implements LookupContributor {

    private final CourseLookupService courses;

    public CourseLookupContributor(CourseLookupService courses) {
        this.courses = courses;
    }

    @Override
    public void contribute(Map<String, Object> lookups) {
        lookups.put("courses", courses.findAllLive());
    }
}
