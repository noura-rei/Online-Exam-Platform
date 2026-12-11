
package com.examplatform.question_service.repository;

import com.examplatform.question_service.entity.Question;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionRepository
        extends JpaRepository<Question, Long> {
}
