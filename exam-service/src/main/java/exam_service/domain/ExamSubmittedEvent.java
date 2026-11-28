package exam_service.domain;

import java.util.Map;

public record ExamSubmittedEvent(Long sessionId,Long examId,long studentId,Map<Long,String> answers){}