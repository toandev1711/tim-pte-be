package vn.timpte.backend.posts.dto;

import java.util.List;

/** The CSV export of posts: file name, header and one row per post. */
public record PostExport(String fileName, List<String> header, List<List<?>> rows) {
}
