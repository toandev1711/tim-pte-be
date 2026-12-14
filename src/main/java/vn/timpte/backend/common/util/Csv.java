package vn.timpte.backend.common.util;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** CSV exports (BR-95): UTF-8 with BOM (for Excel), every cell quoted, CRLF line ends. */
public final class Csv {

    private Csv() {
    }

    public static ResponseEntity<byte[]> download(String fileName, List<String> header, List<List<?>> rows) {
        StringBuilder out = new StringBuilder("﻿");
        appendRow(out, header);
        for (List<?> row : rows) appendRow(out, row);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment().filename(fileName).build());
        headers.setCacheControl("no-store");
        return ResponseEntity.ok().headers(headers).body(out.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static void appendRow(StringBuilder out, List<?> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) out.append(',');
            Object cell = cells.get(i);
            out.append('"').append(cell == null ? "" : String.valueOf(cell).replace("\"", "\"\"")).append('"');
        }
        out.append("\r\n");
    }
}
