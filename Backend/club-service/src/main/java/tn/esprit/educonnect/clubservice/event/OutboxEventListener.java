package tn.esprit.educonnect.clubservice.event;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tn.esprit.educonnect.clubservice.entity.OutboxEvent;
import tn.esprit.educonnect.clubservice.entity.OutboxEventStatus;
import tn.esprit.educonnect.clubservice.repository.OutboxEventRepository;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class OutboxEventListener {
    private final OutboxEventDispatcher outboxEventDispatcher;
    private final OutboxEventRepository outboxEventRepository;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void dispatchCreatedEvent(OutboxEventCreatedEvent event) {
        outboxEventDispatcher.dispatch(event.outboxEventId());
    }

    @Scheduled(fixedDelayString = "${educonnect.rabbitmq.retry-delay-ms:30000}")
    public void dispatchPendingEvents() {
        LocalDateTime now = LocalDateTime.now();
        for (OutboxEvent event : outboxEventRepository
                .findByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                        OutboxEventStatus.PENDING, now)) {
            outboxEventDispatcher.dispatch(event.getId());
        }
    }
}
