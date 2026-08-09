package com.yourcompany.kyc.document.producer;

import com.google.gson.Gson;
import com.yourcompany.kyc.document.exception.NotificationPublishException;

import in.zeta.oms.atropos.client.AtroposPublisherClient;
import in.zeta.oms.atropos.model.PublishMode;
import in.zeta.oms.atropos.response.PublishEventResponse;
import in.zeta.spectra.capture.SpectraLogger;

import olympus.pubsub.model.OperationType;
import olympus.pubsub.model.PubSubEvent;
import olympus.pubsub.model.TopicScope;
import olympus.trace.OlympusSpectra;
import org.apache.http.NameValuePair;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;



import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionStage;

@Component
public class EventProducer {

    private static final SpectraLogger logger = OlympusSpectra.getLogger(EventProducer.class);

    private final PublishMode publishMode;
    private final AtroposPublisherClient atroposPublisherClient;
    private final Gson gson;

    public EventProducer(
            AtroposPublisherClient atroposPublisherClient,
            Gson gson,
            @Value("${atropos.publish.mode}") String publishModeString
    ) {
        this.atroposPublisherClient = atroposPublisherClient;
        this.gson = gson;

        try {
            this.publishMode = PublishMode.valueOf(publishModeString.toUpperCase());
        } catch (IllegalArgumentException e) {
            logger.warn("Invalid publish mode: " + publishModeString).log();
            throw new IllegalArgumentException("Invalid publish mode: " + publishModeString, e);
        } catch (Exception e) {
            logger.error("Unexpected error while getting publish mode: " + e.getMessage(), e).log();
            throw new NotificationPublishException("Unexpected error while getting publish mode", e);
        }
    }

    public CompletionStage<PublishEventResponse> publishEvent(String userId, String subject,String message, String topic) {
        PubSubEvent.Builder builder = buildEvent(userId, subject,message, topic, TopicScope.SYSTEM);
        return atroposPublisherClient.publish(builder, publishMode);
    }


    private PubSubEvent.Builder buildEvent(String userId, String subject,String message, String topic, TopicScope topicScope) {

        return new PubSubEvent.Builder()
                .tenant("0")
                .topicScope(topicScope)
                .objectType(topic)
                .objectID(userId)
                .operationType(OperationType.CREATED)
                .sourceAttributes(new NameValuePair[0])
                .tags(List.of())
                .stateMachineState("default")
                .data(gson.toJsonTree(Map.of(
                        "userId", userId,
                        "subject", subject,
                        "message", message
                )));
    }
}
