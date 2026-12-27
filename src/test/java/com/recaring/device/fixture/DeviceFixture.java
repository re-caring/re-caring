package com.recaring.device.fixture;

import com.recaring.device.dataaccess.entity.WardDeviceToken;
import com.recaring.device.vo.DeviceTokenHash;

import java.util.UUID;

public class DeviceFixture {

    public static final String WARD_KEY = "ward-key-001";
    public static final String RAW_TOKEN = "3f8a1c52-7d4e-4b19-9a6f-2e5c8d0b7a41";
    public static final String RAW_TOKEN_SHA256_HEX = "f2eab26ad5bae5b6db0a9fe531a54273c215854c353b8ffe61a2a89563e3a9ce";

    public static WardDeviceToken createDeviceToken(String wardKey) {
        return WardDeviceToken.builder()
                .wardKey(wardKey)
                .tokenHash(RAW_TOKEN_SHA256_HEX)
                .build();
    }

    public static String newRawToken() {
        return UUID.randomUUID().toString();
    }

    public static WardDeviceToken createDeviceToken(String wardKey, String rawToken) {
        return WardDeviceToken.builder()
                .wardKey(wardKey)
                .tokenHash(DeviceTokenHash.of(rawToken).value())
                .build();
    }

    public static DeviceTokenHash createDeviceTokenHash() {
        return new DeviceTokenHash(RAW_TOKEN_SHA256_HEX);
    }
}
