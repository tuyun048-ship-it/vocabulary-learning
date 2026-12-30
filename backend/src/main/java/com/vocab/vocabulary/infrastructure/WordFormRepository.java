package com.vocab.vocabulary.infrastructure;

import com.vocab.vocabulary.domain.WordForm;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WordFormRepository extends JpaRepository<WordForm, String> {

    List<WordForm> findByWordIdOrderByFormAsc(String wordId);
}
