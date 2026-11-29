package tn.esprit.educonnect.examservice.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Implémentation utilisée lorsque la messagerie est désactivée
 * (tests ou exécution locale sans RabbitMQ).
 */
@Component
@ConditionalOnProperty(
        name = "educonnect.rabbitmq.enabled",
        havingValue = "false"
)
public class NoOpResultatEventPublisher implements ResultatEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(NoOpResultatEventPublisher.class);

    @Override
    public void publier(ResultatPublieEvent event) {
        log.info("RabbitMQ désactivé : événement ResultatPublie {} non envoyé (idResultat={}).",
                event.eventId(), event.idResultat());
    }
}
