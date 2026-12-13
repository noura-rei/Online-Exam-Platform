
package com.examplatform.question_service.service;

import com.examplatform.question_service.dto.*;
import com.examplatform.question_service.entity.*;
import com.examplatform.question_service.repository.QuestionRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class QuestionServiceImpl implements QuestionService {

    private final QuestionRepository questionRepository;

    public QuestionServiceImpl(QuestionRepository questionRepository) {
        this.questionRepository = questionRepository;
    }

    @Override
    public QuestionResponse createQuestion(QuestionRequest request) {
        validateQuestion(request);

        Question question = new Question(
                request.content().trim(),
                request.type(),
                request.difficulty(),
                request.points(),
                normalizeExpectedAnswer(request)
        );

        question.setTag(request.tag());
        question.setTolerance(request.tolerance());
        addOptions(question, request);

        Question savedQuestion = questionRepository.save(question);

        return toResponse(savedQuestion);
    }

    @Override
    @Transactional(readOnly = true)
    public QuestionResponse getQuestionById(Long id) {
        Question question = findQuestion(id);
        return toResponse(question);
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionResponse> getAllQuestions() {
        return questionRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public QuestionResponse updateQuestion(
            Long id,
            QuestionRequest request) {

        validateQuestion(request);

        Question question = findQuestion(id);

        question.setContent(request.content().trim());
        question.setType(request.type());
        question.setDifficulty(request.difficulty());
        question.setPoints(request.points());
        question.setExpectedAnswer(normalizeExpectedAnswer(request));

        question.setTag(request.tag());
        question.setTolerance(request.tolerance());
        question.clearOptions();
        addOptions(question, request);

        Question updatedQuestion = questionRepository.save(question);

        return toResponse(updatedQuestion);
    }

    @Override
    public void deleteQuestion(Long id) {
        Question question = findQuestion(id);
        questionRepository.delete(question);
    }

    private Question findQuestion(Long id) {
        return questionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Question not found with id: " + id
                ));
    }

    private void validateQuestion(QuestionRequest request) {

        List<OptionRequest> options = request.options();

        if (request.type() == QuestionType.SHORT_ANSWER) {

            if (request.expectedAnswer() == null
                    || request.expectedAnswer().isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Expected answer is required for short-answer questions"
                );
            }

            if (!options.isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Short-answer questions cannot contain options"
                );
            }

            return;
        }

        if (request.expectedAnswer() != null
                && !request.expectedAnswer().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Expected answer is only allowed for short-answer questions"
            );
        }

        if (request.type() == QuestionType.TRUE_FALSE
                && options.size() != 2) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "True/false questions must have exactly two options"
            );
        }

        if (request.type() == QuestionType.MCQ
                && options.size() < 2) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "MCQ questions must have at least two options"
            );
        }

        long correctCount = options.stream()
                .filter(OptionRequest::correct)
                .count();

        if (correctCount != 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A question must have exactly one correct option"
            );
        }
    }

    private String normalizeExpectedAnswer(QuestionRequest request) {
        if (request.type() != QuestionType.SHORT_ANSWER) {
            return null;
        }

        return request.expectedAnswer().trim();
    }

    private void addOptions(Question question, QuestionRequest request) {
        for (OptionRequest optionRequest : request.options()) {
            Option option = new Option(
                    optionRequest.content().trim(),
                    optionRequest.correct()
            );

            question.addOption(option);
        }
    }

    private QuestionResponse toResponse(Question question) {

        List<OptionResponse> optionResponses = question.getOptions()
                .stream()
                .map(option -> new OptionResponse(
                        option.getId(),
                        option.getContent()
                ))
                .toList();

        return new QuestionResponse(
                question.getId(),
                question.getContent(),
                question.getType(),
                question.getDifficulty(),
                question.getPoints(),
                optionResponses,
                question.getCreatedAt(),
                question.getUpdatedAt(),
                question.getTag()
        );
    }
    @Override
    @Transactional(readOnly = true)
    public QuestionAnswerKeyResponse getAnswerKeyById(Long id) {
        Question question = findQuestion(id);

        String correctAnswer;
        if (question.getType() == QuestionType.SHORT_ANSWER) {
            correctAnswer = question.getExpectedAnswer();
        } else {
            correctAnswer = question.getOptions().stream()
                    .filter(Option::isCorrect)
                    .map(Option::getContent)
                    .findFirst()
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.INTERNAL_SERVER_ERROR,
                            "No correct option configured for question: " + id
                    ));
        }

        return new QuestionAnswerKeyResponse(
                question.getId(),
                question.getType(),
                question.getPoints() != null ? question.getPoints().doubleValue() : 0.0,
                correctAnswer,
                question.getTolerance() != null ? Math.abs(question.getTolerance()) : 0.0
        );
    }
}
