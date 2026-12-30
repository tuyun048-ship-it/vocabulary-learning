package com.vocab.question.infrastructure;

import com.vocab.question.domain.Question;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QuestionRepository extends JpaRepository<Question, String> {

    List<Question> findByWordIdAndStatusOrderByDifficultyLevelAscIdAsc(String wordId, String status);
}
