package vn.timpte.backend.testattempts.service.impl;

import java.util.Locale;
import java.util.Map;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;
import vn.timpte.backend.common.storage.FileStorage;
import vn.timpte.backend.testattempts.dto.AnswerUpload;
import vn.timpte.backend.testattempts.entity.TestAnswer;
import vn.timpte.backend.testattempts.repository.TestAnswerRepository;

/**
 * The learners' recordings under the storage folder "recordings/&lt;attemptId&gt;/": saved with
 * an answer, streamed back (with byte ranges, so the player can seek) to the admin and the
 * report page.
 */
@Component
public class RecordingStore {

    static final String FOLDER = "recordings";
    static final int MAX_AUDIO_BYTES = 5 * 1024 * 1024;
    private static final Map<String, String> AUDIO_TYPES = Map.of(
            "audio/webm", "webm", "audio/ogg", "ogg", "audio/mp4", "m4a", "audio/mpeg", "mp3", "audio/wav", "wav");
    private static final Map<String, String> AUDIO_CONTENT = Map.of(
            "webm", "audio/webm", "ogg", "audio/ogg", "m4a", "audio/mp4", "mp3", "audio/mpeg", "wav", "audio/wav");

    private final FileStorage storage;
    private final TestAnswerRepository answers;

    public RecordingStore(FileStorage storage, TestAnswerRepository answers) {
        this.storage = storage;
        this.answers = answers;
    }

    /**
     * Saves a recording of {@code questionId}: 415 UNSUPPORTED_FILE_TYPE unless WebM, Ogg, MP4,
     * MP3 or WAV; 413 FILE_TOO_LARGE above 5 MB. Returns the stored path.
     */
    String save(String attemptId, String questionId, AnswerUpload.Audio audio) {
        String ext = AUDIO_TYPES.get(mimeType(audio.contentType()));
        if (ext == null) throw new AppException(ErrorCode.UNSUPPORTED_FILE_TYPE, "Định dạng ghi âm chưa hỗ trợ.");
        if (audio.bytes().length > MAX_AUDIO_BYTES) throw new AppException(ErrorCode.FILE_TOO_LARGE, "Bản ghi âm vượt quá 5 MB.");
        String folder = FOLDER + "/" + attemptId;
        String name = questionId.replaceAll("[^\\w-]", "_") + "." + ext;
        storage.save(folder, name, audio.bytes());
        return folder + "/" + name;
    }

    /** The recording of an attempt's answer; 404 RECORDING_NOT_FOUND when there is none. */
    ResponseEntity<Resource> serve(String attemptId, String questionId) {
        TestAnswer answer = answers.findFirstByAttemptIdAndQuestionIdAndDeletedAtIsNullOrderByInsertSeqAsc(attemptId, questionId).orElse(null);
        String path = answer == null ? null : answer.getAudioPath();
        int slash = path == null ? -1 : path.lastIndexOf('/');
        if (path == null || path.isEmpty() || slash < 0) throw new AppException(ErrorCode.RECORDING_NOT_FOUND);
        String folder = path.substring(0, slash);
        String name = path.substring(slash + 1);
        if (!folder.startsWith(FOLDER + "/") || folder.contains("..") || !storage.exists(folder, name)) throw new AppException(ErrorCode.RECORDING_NOT_FOUND);
        String ext = name.substring(name.lastIndexOf('.') + 1);
        return storage.serve(storage.resolve(folder, name), AUDIO_CONTENT.getOrDefault(ext, "application/octet-stream"), "private, no-store");
    }

    /**
     * The type of an uploaded file as the browser's File API reports it (lower case, or "" when
     * it has characters outside printable ASCII), without parameters.
     */
    static String mimeType(String contentType) {
        if (contentType == null) return "";
        for (int i = 0; i < contentType.length(); i++) {
            char c = contentType.charAt(i);
            if (c < 0x20 || c > 0x7E) return "";
        }
        String type = contentType.toLowerCase(Locale.ROOT);
        int semicolon = type.indexOf(';');
        return vn.timpte.backend.common.util.JsCoercion.trim(semicolon < 0 ? type : type.substring(0, semicolon));
    }
}
