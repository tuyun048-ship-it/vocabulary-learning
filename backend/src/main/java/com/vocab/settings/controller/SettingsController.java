package com.vocab.settings.controller;

import com.vocab.common.config.LocalUserContext;
import com.vocab.common.result.ApiResponse;
import com.vocab.settings.application.SettingsService;
import com.vocab.settings.dto.SettingsResponse;
import com.vocab.settings.dto.UpdateSettingsRequest;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Validated
public class SettingsController {

    private final SettingsService settingsService;

    public SettingsController(SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @GetMapping("/settings")
    public ApiResponse<SettingsResponse> getSettings() {
        return ApiResponse.success(
                settingsService.getSettings(LocalUserContext.LOCAL_USER_ID)
        );
    }

    @PutMapping("/settings")
    public ApiResponse<SettingsResponse> updateSettings(
            @Valid @RequestBody UpdateSettingsRequest request
    ) {
        return ApiResponse.success(
                settingsService.updateSettings(LocalUserContext.LOCAL_USER_ID, request)
        );
    }
}
