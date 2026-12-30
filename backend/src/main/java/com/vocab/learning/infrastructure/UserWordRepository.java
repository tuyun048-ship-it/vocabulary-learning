package com.vocab.learning.infrastructure;

import com.vocab.learning.domain.UserWord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserWordRepository extends JpaRepository<UserWord, String> {

    List<UserWord> findByUserId(String userId);

    List<UserWord> findByUserIdAndWordIdIn(String userId, Collection<String> wordIds);

    Optional<UserWord> findByUserIdAndWordId(String userId, String wordId);

    List<UserWord> findByUserIdOrderByLastSeenAtAscCreatedAtAsc(String userId);
}
