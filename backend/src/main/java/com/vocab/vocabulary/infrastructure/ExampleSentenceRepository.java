package com.vocab.vocabulary.infrastructure;

import com.vocab.vocabulary.domain.ExampleSentence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExampleSentenceRepository extends JpaRepository<ExampleSentence, String> {

    List<ExampleSentence> findByWordIdOrderByDifficultyLevelAscCreatedAtAsc(String wordId);
}
