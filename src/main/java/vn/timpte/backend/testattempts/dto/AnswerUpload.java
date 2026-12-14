package vn.timpte.backend.testattempts.dto;

import tools.jackson.databind.node.ObjectNode;

/**
 * Body of PUT /answers/:questionId: JSON, or multipart with the recording in {@code audio} and
 * the other fields as text.
 *
 * @param fields the JSON body, or the multipart text fields (as strings)
 * @param audio  the recording, or null
 */
public record AnswerUpload(ObjectNode fields, Audio audio) {

    /** An uploaded recording: its declared type ("audio/webm;codecs=opus"…) and bytes. */
    public record Audio(String contentType, byte[] bytes) {
    }
}
