package com.vocab.vocabulary.infrastructure;

import com.vocab.vocabulary.domain.Word;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;

public interface WordRepository extends JpaRepository<Word, String>, JpaSpecificationExecutor<Word> {

    List<Word> findByStatusOrderByDifficultyLevelAscSpellingAsc(String status);
}
