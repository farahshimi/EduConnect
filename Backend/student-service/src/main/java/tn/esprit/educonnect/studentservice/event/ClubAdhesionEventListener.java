package tn.esprit.educonnect.studentservice.event;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.educonnect.studentservice.entity.AdhesionAcceptee;
import tn.esprit.educonnect.studentservice.repository.AdhesionAccepteeRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Component
@RequiredArgsConstructor
public class ClubAdhesionEventListener {

    private final JsonMapper jsonMapper;
    private final AdhesionAccepteeRepository repository;

    @RabbitListener(queues = "${educonnect.rabbitmq.club.queue}")
    @Transactional
    public void onAdhesionAcceptee(Message message) {
        AdhesionAccepteeMessage event;
        try {
            event = jsonMapper.readValue(message.getBody(), AdhesionAccepteeMessage.class);
        } catch (JacksonException exception) {
            throw new AmqpRejectAndDontRequeueException(
                    "Message adhesion.acceptee invalide", exception);
        }

        if (event.adhesionId() == null || event.adhesionId() <= 0
                || event.clubId() == null || event.clubId() <= 0
                || event.etudiantId() == null || event.etudiantId() <= 0
                || event.dateAcceptation() == null) {
            throw new AmqpRejectAndDontRequeueException(
                    "Message adhesion.acceptee incomplet");
        }

        String eventId = sha256(message.getBody());
        if (repository.existsById(eventId)) {
            return;
        }

        AdhesionAcceptee accepted = new AdhesionAcceptee();
        accepted.setEventId(eventId);
        accepted.setAdhesionId(event.adhesionId());
        accepted.setClubId(event.clubId());
        accepted.setEtudiantId(event.etudiantId());
        accepted.setDateAcceptation(event.dateAcceptation());
        repository.save(accepted);
    }

    private String sha256(byte[] body) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(body));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
