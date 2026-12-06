package com.recaring.location.implement.detection;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.UUID;

public final class AnomalyStreamProperties {

    public static final String STREAM_KEY = "anomaly-alerts";
    public static final String GROUP_NAME = "recaring-backend";

    public static final String CONSUMER_NAME = resolveConsumerName();

    private AnomalyStreamProperties() {
    }

    private static String resolveConsumerName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return "recaring-" + UUID.randomUUID();
        }
    }
}
