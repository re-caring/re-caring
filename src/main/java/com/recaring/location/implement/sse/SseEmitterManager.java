package com.recaring.location.implement.sse;

import com.recaring.location.implement.gps.GpsHistoryManager;
import com.recaring.location.implement.gps.GpsLatestCacheManager;
import com.recaring.location.vo.Gps;
import com.recaring.location.vo.LocationCollectionInterval;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
public class SseEmitterManager {

    private static final long SSE_TIMEOUT = 5 * 60 * 1000L;
    private static final long POLL_INTERVAL_MS = 10_000L;
    private static final String EVENT_NAME = "location";
    private static final Duration SEND_INTERVAL_TOLERANCE = Duration.ofSeconds(10);

    private final GpsLatestCacheManager gpsLatestCacheManager;
    private final GpsHistoryManager gpsHistoryManager;
    private final Executor ssePollExecutor;

    private final AtomicInteger activeConnections = new AtomicInteger();
    private final Counter sendFailures;
    private final Counter removedCompletion;
    private final Counter removedTimeout;
    private final Counter removedError;

    public SseEmitterManager(MeterRegistry registry,
                             GpsLatestCacheManager gpsLatestCacheManager,
                             GpsHistoryManager gpsHistoryManager,
                             @Qualifier("ssePollExecutor") Executor ssePollExecutor) {
        this.gpsLatestCacheManager = gpsLatestCacheManager;
        this.gpsHistoryManager = gpsHistoryManager;
        this.ssePollExecutor = ssePollExecutor;

        this.sendFailures      = registry.counter("sse.emitter.send.failures");
        this.removedCompletion = registry.counter("sse.emitter.removed", "reason", "completion");
        this.removedTimeout    = registry.counter("sse.emitter.removed", "reason", "timeout");
        this.removedError      = registry.counter("sse.emitter.removed", "reason", "error");

        Gauge.builder("sse.active.connections", activeConnections, AtomicInteger::get)
                .register(registry);
    }

    // todo 5분이 지나면 프론트에서 자동으로 재연결하느 로직 있어야 함
    public SseEmitter connect(String wardKey, LocationCollectionInterval sendInterval) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);
        AtomicBoolean active = new AtomicBoolean(true);

        emitter.onCompletion(() -> stop(active, removedCompletion));
        emitter.onTimeout(()    -> { stop(active, removedTimeout); completeQuietly(emitter, null); });
        emitter.onError(e       -> stop(active, removedError));

        activeConnections.incrementAndGet();

        Duration minGap = Duration.ofSeconds(sendInterval.seconds()).minus(SEND_INTERVAL_TOLERANCE);
        ssePollExecutor.execute(() -> pollLoop(emitter, wardKey, minGap, active));

        return emitter;
    }

    private void pollLoop(SseEmitter emitter, String wardKey, Duration minGap, AtomicBoolean active) {
        Gps lastSent = null;
        try {
            lastSent = sendInitial(emitter, wardKey);
            while (active.get()) {
                Thread.sleep(POLL_INTERVAL_MS);
                if (!active.get()) {
                    break;
                }
                Optional<Gps> latest = gpsLatestCacheManager.findDisplayable(wardKey);
                if (latest.isPresent() && isDue(latest.get(), lastSent, minGap)) {
                    emitter.send(SseEmitter.event().name(EVENT_NAME).data(latest.get()));
                    lastSent = latest.get();
                } else {
                    emitter.send(SseEmitter.event().comment(""));
                }
            }
        } catch (IOException | IllegalStateException e) {
            log.debug("[SseEvent : SendClosed]: wardKey={} | error={}", wardKey, e.getMessage());
            sendFailures.increment();
            stop(active, removedError);
            completeQuietly(emitter, null);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            stop(active, removedCompletion);
            completeQuietly(emitter, null);
        } catch (Exception e) {
            log.warn("[SseEvent : UnexpectedClosed]: wardKey={} | error={}", wardKey, e.getMessage(), e);
            sendFailures.increment();
            stop(active, removedError);
            completeQuietly(emitter, null);
        }
    }

    private boolean isDue(Gps latest, Gps lastSent, Duration minGap) {
        if (lastSent == null) {
            return true;
        }
        if (latest.equals(lastSent)) {
            return false;
        }
        return !latest.recordedAt().isBefore(lastSent.recordedAt().plus(minGap));
    }

    private Gps sendInitial(SseEmitter emitter, String wardKey) throws IOException {
        Optional<Gps> initial = gpsLatestCacheManager.findDisplayable(wardKey)
                .or(() -> gpsHistoryManager.findLatestDisplayable(wardKey));
        if (initial.isEmpty()) {
            emitter.send(SseEmitter.event().comment(""));
            return null;
        }
        emitter.send(SseEmitter.event().name(EVENT_NAME).data(initial.get()));
        return initial.get();
    }

    private void stop(AtomicBoolean active, Counter reasonCounter) {
        if (active.compareAndSet(true, false)) {
            activeConnections.decrementAndGet();
            reasonCounter.increment();
        }
    }

    private void completeQuietly(SseEmitter emitter, Throwable e) {
        try {
            if (e != null) {
                emitter.completeWithError(e);
            } else {
                emitter.complete();
            }
        } catch (Exception ignored) {
        }
    }
}
