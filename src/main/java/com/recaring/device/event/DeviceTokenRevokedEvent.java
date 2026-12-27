package com.recaring.device.event;

import com.recaring.device.vo.DeviceTokenHash;

public record DeviceTokenRevokedEvent(String wardKey, DeviceTokenHash tokenHash) {
}
