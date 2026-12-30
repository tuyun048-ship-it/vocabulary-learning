package com.vocab.settings.infrastructure;

import com.vocab.settings.domain.UserSetting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserSettingRepository extends JpaRepository<UserSetting, String> {

    Optional<UserSetting> findByUserIdAndSettingKey(String userId, String settingKey);

    List<UserSetting> findByUserId(String userId);
}
