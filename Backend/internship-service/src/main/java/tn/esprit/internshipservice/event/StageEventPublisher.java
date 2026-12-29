package tn.esprit.internshipservice.event;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class StageEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final JsonMapper jsonMapper;

    public void publierStageCree(Long idOffre) {

        String eventId = UUID.randomUUID().toString();

        String payload = jsonMapper.writeValueAsString(
                Map.of(
                        "eventId", eventId,
                        "eventType", "StageCree",
                        "idOffre", idOffre
                )
        );

        rabbitTemplate.convertAndSend(
                "educonnect.exchange",
                "stage.cree",
                payload,
                message -> {
                    message.getMessageProperties()
                            .setContentType("application/json");

                    message.getMessageProperties()
                            .setMessageId(eventId);

                    message.getMessageProperties()
                            .setDeliveryMode(
                                    MessageDeliveryMode.PERSISTENT
                            );

                    return message;
                }
        );

        System.out.println(
                "Evenement StageCree envoye : " + eventId
        );
    }
}