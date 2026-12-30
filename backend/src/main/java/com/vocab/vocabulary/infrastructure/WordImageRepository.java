package com.vocab.vocabulary.infrastructure;

import com.vocab.vocabulary.domain.WordImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WordImageRepository extends JpaRepository<WordImage, String> {

    List<WordImage> findByWordIdOrderByPriorityAscCreatedAtAsc(String wordId);
}
