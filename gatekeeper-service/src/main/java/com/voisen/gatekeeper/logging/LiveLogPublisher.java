package com.voisen.gatekeeper.logging;

import com.voisen.gatekeeper.config.GatewayLiveLogProperties;
import com.voisen.gatekeeper.dto.LogStreamEvent;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * 实时日志广播中心，供 SSE 订阅与 Log4j2 Appender 使用。
 */
@Component
public class LiveLogPublisher {

    private final Sinks.Many<LogStreamEvent> sink;
    private final Deque<LogStreamEvent> history;
    private final int bufferSize;

    public LiveLogPublisher(GatewayLiveLogProperties properties) {
        this.bufferSize = Math.max(100, properties.getBufferSize());
        this.sink = Sinks.many().multicast().onBackpressureBuffer(bufferSize, false);
        this.history = new ArrayDeque<>(bufferSize);
    }

    public void publish(LogStreamEvent event) {
        if (event == null) {
            return;
        }
        synchronized (history) {
            if (history.size() >= bufferSize) {
                history.pollFirst();
            }
            history.addLast(event);
        }
        sink.tryEmitNext(event);
    }

    public Flux<LogStreamEvent> stream(String loggerFilter, String levelFilter, boolean replay) {
        Flux<LogStreamEvent> source = replay
                ? Flux.concat(Flux.fromIterable(snapshot()), sink.asFlux())
                : sink.asFlux();
        return source
                .filter(event -> matchesLogger(event, loggerFilter))
                .filter(event -> matchesLevel(event, levelFilter));
    }

    private Iterable<LogStreamEvent> snapshot() {
        synchronized (history) {
            return new java.util.ArrayList<>(history);
        }
    }

    private boolean matchesLogger(LogStreamEvent event, String loggerFilter) {
        if (!StringUtils.hasText(loggerFilter) || "all".equalsIgnoreCase(loggerFilter)) {
            return true;
        }
        return event.logger() != null && event.logger().contains(loggerFilter);
    }

    private boolean matchesLevel(LogStreamEvent event, String levelFilter) {
        if (!StringUtils.hasText(levelFilter) || "all".equalsIgnoreCase(levelFilter)) {
            return true;
        }
        return event.level() != null
                && event.level().equalsIgnoreCase(levelFilter.trim());
    }
}
