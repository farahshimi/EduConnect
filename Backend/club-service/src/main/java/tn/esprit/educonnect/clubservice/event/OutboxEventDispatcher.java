package tn.esprit.educonnect.clubservice.event;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.AmqpException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.educonnect.clubservice.entity.OutboxEvent;
import tn.esprit.educonnect.clubservice.entity.OutboxEventStatus;
import tn.esprit.educonnect.clubservice.repository.OutboxEventRepository;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class OutboxEventDispatcher {
    private final OutboxEventRepository outboxEventRepository;
    private final OutboxEventPublisher outboxEventPublisher;

    @Value("${educonnect.rabbitmq.retry-delay-ms:30000}")
    private long retryDelayMs;

    @Value("${educonnect.rabbitmq.max-retries:10}")
    private int maxRetries;

    @Transactional
    public void dispatch(Long outboxEventId) {
        OutboxEvent outboxEvent = outboxEventRepository.findById(outboxEventId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Evenement outbox introuvable: " + outboxEventId));

        if (outboxEvent.getStatus() != OutboxEventStatus.PENDING) {
            return;
        }

        try {
            outboxEventPublisher.publish(outboxEvent);
            outboxEvent.setAttemptCount(outboxEvent.getAttemptCount() + 1);
            outboxEvent.setStatus(OutboxEventStatus.SENT);
            outboxEvent.setSentAt(LocalDateTime.now());
            outboxEvent.setLastError(null);
        } catch (AmqpException exception) {
            registerFailure(outboxEvent, exception);
        }

        outboxEventRepository.save(outboxEvent);
    }

    private void registerFailure(OutboxEvent outboxEvent, AmqpException exception) {
        int attemptCount = outboxEvent.getAttemptCount() + 1;
        outboxEvent.setAttemptCount(attemptCount);
        outboxEvent.setLastError(exception.getMessage());

        if (attemptCount >= maxRetries) {
            outboxEvent.setStatus(OutboxEventStatus.FAILED);
            return;
        }

        outboxEvent.setStatus(OutboxEventStatus.PENDING);
        outboxEvent.setNextAttemptAt(
                LocalDateTime.now().plus(Duration.ofMillis(retryDelayMs)));
    }
}
