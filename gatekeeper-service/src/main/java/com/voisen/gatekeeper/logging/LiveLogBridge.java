package com.voisen.gatekeeper.logging;

import com.voisen.gatekeeper.dto.LogStreamEvent;
import org.springframework.stereotype.Component;

/**
 * 连接 Log4j2 Appender 与 Spring 管理的 {@link LiveLogPublisher}。
 */
@Component
public class LiveLogBridge {

    private static volatile LiveLogPublisher publisher;

    public LiveLogBridge(LiveLogPublisher publisher) {
        LiveLogBridge.publisher = publisher;
    }

    public static void publish(LogStreamEvent event) {
        LiveLogPublisher target = publisher;
        if (target != null) {
            target.publish(event);
        }
    }
}
