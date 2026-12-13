package exam_service.application;

import exam_service.domain.Exam;
import exam_service.domain.ExamNotFoundException;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ExamService {
    private final ExamRepository exams;

    public ExamService(ExamRepository exams) { this.exams = exams; }

    public Exam create(Exam exam) { return exams.save(exam); }

    public Exam publish(Long id) {
        Exam exam = get(id);
        exam.publish();
        return exams.save(exam);
    }

    public Exam get(Long id) {
        return exams.findById(id).orElseThrow(() -> new ExamNotFoundException("Exam not found: " + id));
    }
    public List<Exam> list() {
        return exams.findAll();
    }
}
