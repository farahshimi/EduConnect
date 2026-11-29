package tn.esprit.educonnect.examservice.event;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.educonnect.examservice.entity.OutboxEvent;
import tn.esprit.educonnect.examservice.repository.OutboxEventRepository;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Publication RabbitMQ fiable via une boîte d'envoi locale (outbox).
 *
 * <p>Le résultat est publié dans la base H2 du MS3 dans la même transaction
 * que l'événement outbox. L'envoi RabbitMQ est ensuite tenté immédiatement ;
 * en cas d'échec, l'événement reste en attente et un job planifié le réémet
 * avec le même {@code eventId} (idempotence côté Analytics).</p>
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        name = "educonnect.rabbitmq.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class RabbitResultatEventPublisher implements ResultatEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RabbitResultatEventPublisher.class);
    private static final String TYPE_EVENEMENT = "ResultatPublie";

    private final org.springframework.amqp.rabbit.core.RabbitTemplate rabbitTemplate;
    private final OutboxEventRepository outboxEventRepository;
    private final JsonMapper jsonMapper;

    @Value("${educonnect.rabbitmq.exchange:educonnect.exchange}")
    private String exchange;

    @Value("${educonnect.rabbitmq.resultat-publie-routing-key:resultat.publie}")
    private String routingKey;

    @Override
    @Transactional
    public void publier(ResultatPublieEvent event) {
        String payload;
        try {
            payload = jsonMapper.writeValueAsString(event);
        } catch (Exception ex) {
            log.error("Impossible de sérialiser l'événement {} : {}", event.eventId(), ex.getMessage(), ex);
            return;
        }

        OutboxEvent outbox = OutboxEvent.builder()
                .id(event.eventId())
                .type(TYPE_EVENEMENT)
                .payload(payload)
                .createdAt(LocalDateTime.now())
                .build();
        outboxEventRepository.save(outbox);

        envoyer(outbox);
    }

    /**
     * Réémet périodiquement les événements non acquittés par RabbitMQ.
     */
    @Scheduled(fixedDelayString = "${educonnect.rabbitmq.retry-delay-ms:30000}")
    public void reenvoyerEvenementsEnAttente() {
        List<OutboxEvent> evenements = outboxEventRepository.findTop50BySentAtIsNullOrderByCreatedAtAsc();
        if (evenements.isEmpty()) {
            return;
        }
        log.info("Nouvelle tentative d'envoi de {} événement(s) en attente.", evenements.size());
        for (OutboxEvent evenement : evenements) {
            envoyer(evenement);
        }
    }

    private synchronized void envoyer(OutboxEvent outbox) {
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, outbox.getPayload(), message -> {
                var properties = message.getMessageProperties();
                properties.setMessageId(outbox.getId());
                properties.setContentType("application/json");
                properties.setContentEncoding("UTF-8");
                properties.setDeliveryMode(org.springframework.amqp.core.MessageDeliveryMode.PERSISTENT);
                properties.setHeader("eventType", outbox.getType());
                return message;
            });

            outbox.setSentAt(LocalDateTime.now());
            outbox.setAttempts(outbox.getAttempts() + 1);
            outbox.setLastError(null);
            outboxEventRepository.save(outbox);
            log.info("Événement {} ({}) envoyé à RabbitMQ.", outbox.getId(), outbox.getType());
        } catch (Exception ex) {
            outbox.setAttempts(outbox.getAttempts() + 1);
            outbox.setLastError(tronquer(ex.getMessage()));
            outboxEventRepository.save(outbox);
            log.warn("Échec de l'envoi de l'événement {} vers RabbitMQ. Il sera réessayé : {}",
                    outbox.getId(), ex.getMessage());
        }
    }

    private String tronquer(String message) {
        if (message == null) {
            return "Erreur inconnue";
        }
        return message.length() <= 1000 ? message : message.substring(0, 1000);
    }
}
