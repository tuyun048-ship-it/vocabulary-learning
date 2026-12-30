package com.vocab.learning.infrastructure;

import com.vocab.learning.domain.WordRelationMember;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WordRelationMemberRepository extends JpaRepository<WordRelationMember, String> {

    List<WordRelationMember> findByWordId(String wordId);
}
