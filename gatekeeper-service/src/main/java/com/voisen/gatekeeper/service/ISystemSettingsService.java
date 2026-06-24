package com.voisen.gatekeeper.service;

import com.voisen.gatekeeper.dto.SystemSettingsRequest;
import com.voisen.gatekeeper.dto.SystemSettingsResponse;
import com.voisen.gatekeeper.model.ClientIpSourceConfig;

public interface ISystemSettingsService {

    SystemSettingsResponse getSettings();

    SystemSettingsResponse updateSettings(SystemSettingsRequest request);

    ClientIpSourceConfig getClientIpSourceConfig();
}
