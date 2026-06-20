package com.voisen.gatekeeper.logging;

import com.voisen.gatekeeper.dto.LogStreamEvent;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.Core;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.apache.logging.log4j.core.config.plugins.Plugin;
import org.apache.logging.log4j.core.config.plugins.PluginAttribute;
import org.apache.logging.log4j.core.config.plugins.PluginElement;
import org.apache.logging.log4j.core.config.plugins.PluginFactory;
import org.apache.logging.log4j.core.layout.PatternLayout;

/**
 * 将 Log4j2 日志事件推送到 {@link LiveLogPublisher}，供管理端 SSE 展示。
 */
@Plugin(name = "LiveLog", category = Core.CATEGORY_NAME, elementType = Appender.ELEMENT_TYPE, printObject = true)
public class LiveLogAppender extends AbstractAppender {

    protected LiveLogAppender(String name, Filter filter) {
        super(name, filter, PatternLayout.createDefaultLayout(), true, Property.EMPTY_ARRAY);
    }

    @Override
    public void append(LogEvent event) {
        LiveLogBridge.publish(LogStreamEvent.builder()
                .timestamp(event.getTimeMillis())
                .level(event.getLevel().name())
                .logger(event.getLoggerName())
                .message(event.getMessage().getFormattedMessage())
                .build());
    }

    @PluginFactory
    public static LiveLogAppender createAppender(
            @PluginAttribute("name") String name,
            @PluginElement("Filter") Filter filter) {
        if (name == null) {
            return null;
        }
        return new LiveLogAppender(name, filter);
    }
}
