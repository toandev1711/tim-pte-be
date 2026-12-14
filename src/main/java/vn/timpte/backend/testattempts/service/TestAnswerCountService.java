package vn.timpte.backend.testattempts.service;

import java.util.Map;

/** Answers per question, for the question bank's "đã có bài làm" lock (FN-05). */
public interface TestAnswerCountService {

    /** questionId → number of saved answers (every attempt, deleted ones included). */
    Map<String, Long> answerCounts();
}
