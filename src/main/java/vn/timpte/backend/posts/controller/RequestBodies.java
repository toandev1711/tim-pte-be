package vn.timpte.backend.posts.controller;

import java.nio.charset.StandardCharsets;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;

/**
 * JSON bodies read the way the original API reads them: whatever the content type, an empty body
 * is {@code {}}, text that is not JSON is 400 "không phải JSON hợp lệ" and JSON that is not an object
 * is 400 "phải là một object JSON". Fields are then read loosely by the services.
 */
final class RequestBodies {

    private RequestBodies() {
    }

    static ObjectNode object(byte[] raw, JsonMapper mapper) {
        if (raw == null || raw.length == 0) return mapper.createObjectNode();
        JsonNode node;
        try {
            node = mapper.readTree(new String(raw, StandardCharsets.UTF_8));
        } catch (JacksonException e) {
            throw new AppException(ErrorCode.BAD_REQUEST, "Nội dung gửi lên không phải JSON hợp lệ.");
        }
        if (node == null || node.isMissingNode()) throw new AppException(ErrorCode.BAD_REQUEST, "Nội dung gửi lên không phải JSON hợp lệ.");
        if (!node.isObject()) throw new AppException(ErrorCode.BAD_REQUEST, "Nội dung gửi lên phải là một object JSON.");
        return (ObjectNode) node;
    }
}
