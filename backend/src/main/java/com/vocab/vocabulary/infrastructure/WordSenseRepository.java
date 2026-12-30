package com.vocab.vocabulary.infrastructure;

import com.vocab.vocabulary.domain.WordSense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface WordSenseRepository extends JpaRepository<WordSense, String> {

    List<WordSense> findByWordIdOrderByPriorityAsc(String wordId);

    List<WordSense> findByWordIdInOrderByWordIdAscPriorityAsc(Collection<String> wordIds);
}
