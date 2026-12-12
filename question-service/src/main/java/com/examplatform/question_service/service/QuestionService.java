
package com.examplatform.question_service.service;

import com.examplatform.question_service.dto.QuestionRequest;
import com.examplatform.question_service.dto.QuestionAnswerKeyResponse;
import com.examplatform.question_service.dto.QuestionResponse;

import java.util.List;

public interface QuestionService {

    QuestionResponse createQuestion(QuestionRequest request);

    QuestionResponse getQuestionById(Long id);

    List<QuestionResponse> getAllQuestions();

    QuestionResponse updateQuestion(Long id, QuestionRequest request);

    void deleteQuestion(Long id);
    QuestionAnswerKeyResponse getAnswerKeyById(Long id);
}
