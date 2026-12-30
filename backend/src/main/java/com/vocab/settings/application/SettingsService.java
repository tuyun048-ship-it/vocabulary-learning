package com.vocab.settings.application;

import com.vocab.settings.domain.UserSetting;
import com.vocab.settings.dto.SettingsResponse;
import com.vocab.settings.dto.UpdateSettingsRequest;
import com.vocab.settings.infrastructure.UserSettingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class SettingsService {

    public static final int MIN_WORD_LIMIT = 10;
    public static final int MAX_WORD_LIMIT = 50;
    public static final int DEFAULT_LEARNING_WORD_LIMIT = 10;
    public static final int DEFAULT_REVIEW_WORD_LIMIT = 10;
    public static final int DEFAULT_REVIEW_TASK_LIMIT = 20;

    private static final String KEY_LEARNING_WORD_LIMIT = "learning.wordLimit";
    private static final String KEY_REVIEW_WORD_LIMIT = "review.wordLimit";
    private static final String KEY_REVIEW_TASK_LIMIT = "review.taskLimit";
    private static final String VALUE_FIELD = "value";

    private final UserSettingRepository userSettingRepository;

    public SettingsService(UserSettingRepository userSettingRepository) {
        this.userSettingRepository = userSettingRepository;
    }

    @Transactional(readOnly = true)
    public SettingsResponse getSettings(String userId) {
        return new SettingsResponse(
                getIntValue(userId, KEY_LEARNING_WORD_LIMIT, DEFAULT_LEARNING_WORD_LIMIT),
                getIntValue(userId, KEY_REVIEW_WORD_LIMIT, DEFAULT_REVIEW_WORD_LIMIT),
                getIntValue(userId, KEY_REVIEW_TASK_LIMIT, DEFAULT_REVIEW_TASK_LIMIT),
                MIN_WORD_LIMIT,
                MAX_WORD_LIMIT
        );
    }

    @Transactional
    public SettingsResponse updateSettings(String userId, UpdateSettingsRequest request) {
        setIntValue(userId, KEY_LEARNING_WORD_LIMIT, request.learningWordLimit());
        setIntValue(userId, KEY_REVIEW_WORD_LIMIT, request.reviewWordLimit());
        setIntValue(userId, KEY_REVIEW_TASK_LIMIT, request.reviewTaskLimit());
        return getSettings(userId);
    }

    @Transactional(readOnly = true)
    public int getLearningWordLimit(String userId) {
        return getIntValue(userId, KEY_LEARNING_WORD_LIMIT, DEFAULT_LEARNING_WORD_LIMIT);
    }

    @Transactional(readOnly = true)
    public int getReviewWordLimit(String userId) {
        return getIntValue(userId, KEY_REVIEW_WORD_LIMIT, DEFAULT_REVIEW_WORD_LIMIT);
    }

    @Transactional(readOnly = true)
    public int getReviewTaskLimit(String userId) {
        return getIntValue(userId, KEY_REVIEW_TASK_LIMIT, DEFAULT_REVIEW_TASK_LIMIT);
    }

    private int getIntValue(String userId, String settingKey, int defaultValue) {
        Optional<UserSetting> setting =
                userSettingRepository.findByUserIdAndSettingKey(userId, settingKey);
        if (setting.isEmpty()) {
            return defaultValue;
        }
        Map<String, Object> value = setting.get().getSettingValue();
        if (value == null) {
            return defaultValue;
        }
        Object raw = value.get(VALUE_FIELD);
        if (raw instanceof Number number) {
            return number.intValue();
        }
        if (raw instanceof String text) {
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException ignored) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    private void setIntValue(String userId, String settingKey, int value) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        Map<String, Object> settingValue = new LinkedHashMap<>();
        settingValue.put(VALUE_FIELD, value);
        Optional<UserSetting> existing =
                userSettingRepository.findByUserIdAndSettingKey(userId, settingKey);
        if (existing.isPresent()) {
            existing.get().updateValue(settingValue, now);
            userSettingRepository.save(existing.get());
            return;
        }
        userSettingRepository.save(new UserSetting(
                UUID.randomUUID().toString(),
                userId,
                settingKey,
                settingValue,
                now
        ));
    }
}
