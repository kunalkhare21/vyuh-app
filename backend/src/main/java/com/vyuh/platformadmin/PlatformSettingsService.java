package com.vyuh.platformadmin;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlatformSettingsService {

    private static final String MAINTENANCE_MODE = "maintenance_mode";

    private final PlatformSettingRepository settingRepository;

    public PlatformSettingsService(PlatformSettingRepository settingRepository) {
        this.settingRepository = settingRepository;
    }

    @Transactional(readOnly = true)
    public Settings getSettings() {
        return new Settings(getBoolean(MAINTENANCE_MODE, false));
    }

    @Transactional
    public Settings updateSettings(boolean maintenanceMode) {
        save(MAINTENANCE_MODE, Boolean.toString(maintenanceMode));
        return new Settings(maintenanceMode);
    }

    @Transactional(readOnly = true)
    public boolean isMaintenanceMode() {
        return getBoolean(MAINTENANCE_MODE, false);
    }

    private boolean getBoolean(String key, boolean fallback) {
        return settingRepository.findById(key)
                .map(PlatformSetting::getSettingValue)
                .map(Boolean::parseBoolean)
                .orElse(fallback);
    }

    private void save(String key, String value) {
        PlatformSetting setting = settingRepository.findById(key)
                .orElseGet(() -> new PlatformSetting(key, value));
        setting.updateValue(value);
        settingRepository.save(setting);
    }

    public record Settings(boolean maintenanceMode) {
    }
}
