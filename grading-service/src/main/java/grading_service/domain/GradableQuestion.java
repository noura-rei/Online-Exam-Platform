package grading_service.domain;

public record GradableQuestion(long questionId,QuestionType type,String correctAnswer,double points,double tolerance) {}
