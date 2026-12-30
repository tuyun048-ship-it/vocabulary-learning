package com.vocab.settings.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "user_setting")
public class UserSetting {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", length = 36, nullable = false, updatable = false)
    private String id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "user_id", length = 36, nullable = false)
    private String userId;

    @Column(name = "setting_key", length = 100, nullable = false)
    private String settingKey;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "setting_value")
    private Map<String, Object> settingValue;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected UserSetting() {
    }

    public UserSetting(
            String id,
            String userId,
            String settingKey,
            Map<String, Object> settingValue,
            LocalDateTime now
    ) {
        this.id = id;
        this.userId = userId;
        this.settingKey = settingKey;
        this.settingValue = settingValue;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void updateValue(Map<String, Object> settingValue, LocalDateTime now) {
        this.settingValue = settingValue;
        this.updatedAt = now;
    }

    public String getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public String getSettingKey() {
        return settingKey;
    }

    public Map<String, Object> getSettingValue() {
        return settingValue;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
