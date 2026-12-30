package com.vocab.vocabulary.application;

import com.vocab.common.enums.ErrorCode;
import com.vocab.common.exception.BusinessException;
import com.vocab.common.result.PageResponse;
import com.vocab.vocabulary.domain.ExampleSentence;
import com.vocab.vocabulary.domain.Pronunciation;
import com.vocab.vocabulary.domain.Word;
import com.vocab.vocabulary.domain.WordForm;
import com.vocab.vocabulary.domain.WordImage;
import com.vocab.vocabulary.domain.WordSense;
import com.vocab.vocabulary.dto.ExampleSentenceResponse;
import com.vocab.vocabulary.dto.PronunciationResponse;
import com.vocab.vocabulary.dto.WordDetailResponse;
import com.vocab.vocabulary.dto.WordImageResponse;
import com.vocab.vocabulary.dto.WordFormResponse;
import com.vocab.vocabulary.dto.WordListItemResponse;
import com.vocab.vocabulary.dto.WordListQuery;
import com.vocab.vocabulary.dto.WordSenseResponse;
import com.vocab.vocabulary.infrastructure.ExampleSentenceRepository;
import com.vocab.vocabulary.infrastructure.PronunciationRepository;
import com.vocab.vocabulary.infrastructure.WordFormRepository;
import com.vocab.vocabulary.infrastructure.WordImageRepository;
import com.vocab.vocabulary.infrastructure.WordRepository;
import com.vocab.vocabulary.infrastructure.WordSenseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class VocabularyService {

    private static final int MAX_PAGE_SIZE = 100;

    private final WordRepository wordRepository;
    private final WordSenseRepository wordSenseRepository;
    private final ExampleSentenceRepository exampleSentenceRepository;
    private final PronunciationRepository pronunciationRepository;
    private final WordImageRepository wordImageRepository;
    private final WordFormRepository wordFormRepository;

    public VocabularyService(
            WordRepository wordRepository,
            WordSenseRepository wordSenseRepository,
            ExampleSentenceRepository exampleSentenceRepository,
            PronunciationRepository pronunciationRepository,
            WordImageRepository wordImageRepository,
            WordFormRepository wordFormRepository
    ) {
        this.wordRepository = wordRepository;
        this.wordSenseRepository = wordSenseRepository;
        this.exampleSentenceRepository = exampleSentenceRepository;
        this.pronunciationRepository = pronunciationRepository;
        this.wordImageRepository = wordImageRepository;
        this.wordFormRepository = wordFormRepository;
    }

    public PageResponse<WordListItemResponse> getWordList(WordListQuery query) {
        validateQuery(query);

        Pageable pageable = PageRequest.of(
                query.page(),
                query.size(),
                Sort.by(Sort.Order.asc("spelling"))
        );
        Page<Word> words = wordRepository.findAll(buildSpecification(query), pageable);

        List<String> wordIds = words.getContent().stream().map(Word::getId).toList();
        Map<String, List<WordSense>> sensesByWordId = wordIds.isEmpty()
                ? Map.of()
                : wordSenseRepository.findByWordIdInOrderByWordIdAscPriorityAsc(wordIds).stream()
                        .collect(Collectors.groupingBy(WordSense::getWordId));

        List<WordListItemResponse> content = words.getContent().stream()
                .map(word -> WordListItemResponse.from(
                        word,
                        primarySense(sensesByWordId.getOrDefault(word.getId(), List.of()))
                ))
                .toList();

        return PageResponse.of(content, words);
    }

    public Map<String, WordListItemResponse> getWordSummaries(Collection<String> wordIds) {
        if (wordIds == null || wordIds.isEmpty()) {
            return Map.of();
        }
        List<Word> words = wordRepository.findAllById(wordIds);
        List<String> ids = words.stream().map(Word::getId).toList();
        Map<String, List<WordSense>> sensesByWordId = ids.isEmpty()
                ? Map.of()
                : wordSenseRepository.findByWordIdInOrderByWordIdAscPriorityAsc(ids).stream()
                        .collect(Collectors.groupingBy(WordSense::getWordId));
        return words.stream().collect(Collectors.toMap(
                Word::getId,
                word -> WordListItemResponse.from(
                        word,
                        primarySense(sensesByWordId.getOrDefault(word.getId(), List.of()))
                )
        ));
    }

    public WordDetailResponse getWordDetail(String wordId) {
        Word word = requireWord(wordId);
        return WordDetailResponse.from(
                word,
                wordSenseRepository.findByWordIdOrderByPriorityAsc(wordId),
                exampleSentenceRepository.findByWordIdOrderByDifficultyLevelAscCreatedAtAsc(wordId),
                pronunciationRepository.findByWordIdOrderByAccentAsc(wordId),
                wordImageRepository.findByWordIdOrderByPriorityAscCreatedAtAsc(wordId),
                wordFormRepository.findByWordIdOrderByFormAsc(wordId)
        );
    }

    public List<WordSenseResponse> getWordSenses(String wordId) {
        requireWord(wordId);
        return wordSenseRepository.findByWordIdOrderByPriorityAsc(wordId).stream()
                .map(WordSenseResponse::from)
                .toList();
    }

    public List<ExampleSentenceResponse> getExampleSentences(String wordId) {
        requireWord(wordId);
        return exampleSentenceRepository.findByWordIdOrderByDifficultyLevelAscCreatedAtAsc(wordId).stream()
                .map(ExampleSentenceResponse::from)
                .toList();
    }

    public List<PronunciationResponse> getPronunciation(String wordId, String accent) {
        requireWord(wordId);
        List<Pronunciation> pronunciations = accent == null || accent.isBlank()
                ? pronunciationRepository.findByWordIdOrderByAccentAsc(wordId)
                : pronunciationRepository.findByWordIdAndAccentOrderByAccentAsc(
                        wordId,
                        accent.trim().toUpperCase(Locale.ROOT)
                );
        return pronunciations.stream()
                .map(PronunciationResponse::from)
                .toList();
    }

    public List<WordImageResponse> getWordImage(String wordId) {
        requireWord(wordId);
        return wordImageRepository.findByWordIdOrderByPriorityAscCreatedAtAsc(wordId).stream()
                .map(WordImageResponse::from)
                .toList();
    }

    private Word requireWord(String wordId) {
        return wordRepository.findById(wordId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORD_NOT_FOUND));
    }

    private void validateQuery(WordListQuery query) {
        if (query.page() < 0) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "page 必须大于等于 0");
        }
        if (query.size() < 1 || query.size() > MAX_PAGE_SIZE) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "size 必须在 1 到 100 之间");
        }
        if (query.difficultyLevel() != null
                && (query.difficultyLevel() < 1 || query.difficultyLevel() > 10)) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "difficultyLevel 必须在 1 到 10 之间");
        }
        if (query.keyword() != null && query.keyword().length() > 100) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "keyword 长度不能超过 100");
        }
        if (query.frequencyLevel() != null && query.frequencyLevel().length() > 30) {
            throw new BusinessException(ErrorCode.COMMON_INVALID_PARAM, "frequencyLevel 长度不能超过 30");
        }
    }

    private Specification<Word> buildSpecification(WordListQuery query) {
        Specification<Word> specification =
                (root, criteriaQuery, criteriaBuilder) -> criteriaBuilder.conjunction();

        if (query.keyword() != null) {
            String pattern = "%" + escapeLike(query.keyword().toLowerCase(Locale.ROOT)) + "%";
            specification = specification.and((root, criteriaQuery, criteriaBuilder) ->
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("spelling")), pattern, '\\'));
        }
        if (query.frequencyLevel() != null) {
            specification = specification.and((root, criteriaQuery, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("frequencyLevel"), query.frequencyLevel()));
        }
        if (query.difficultyLevel() != null) {
            specification = specification.and((root, criteriaQuery, criteriaBuilder) ->
                    criteriaBuilder.equal(root.get("difficultyLevel"), query.difficultyLevel().byteValue()));
        }
        return specification;
    }

    private static String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private static WordSense primarySense(List<WordSense> senses) {
        if (senses.isEmpty()) {
            return null;
        }
        return senses.stream()
                .filter(WordSense::isPrimary)
                .findFirst()
                .orElse(senses.get(0));
    }
}
