package com.socialanalytics.dashboard.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;

import com.socialanalytics.dashboard.config.JmsConfig;
import com.socialanalytics.dashboard.dto.MetricSnapshotMessage;

@Component
public class MetricSnapshotPublisher {

    private static final Logger log = LoggerFactory.getLogger(MetricSnapshotPublisher.class);

    private final JmsTemplate jmsTemplate;

    public MetricSnapshotPublisher(JmsTemplate jmsTemplate) {
        this.jmsTemplate = jmsTemplate;
    }

    public void publish(MetricSnapshotMessage message) {
        jmsTemplate.convertAndSend(JmsConfig.METRICS_SNAPSHOT_QUEUE, message);
        log.debug("Published snapshot for post {} from thread {}", message.postId(), Thread.currentThread().getName());
    }
}
