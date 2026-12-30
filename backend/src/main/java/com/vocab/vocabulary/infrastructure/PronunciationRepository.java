package com.vocab.vocabulary.infrastructure;

import com.vocab.vocabulary.domain.Pronunciation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PronunciationRepository extends JpaRepository<Pronunciation, String> {

    List<Pronunciation> findByWordIdOrderByAccentAsc(String wordId);

    List<Pronunciation> findByWordIdAndAccentOrderByAccentAsc(String wordId, String accent);
}
