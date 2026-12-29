package tn.esprit.educonnect.clubservice.event;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpException;
import org.springframework.test.util.ReflectionTestUtils;
import tn.esprit.educonnect.clubservice.entity.OutboxEvent;
import tn.esprit.educonnect.clubservice.entity.OutboxEventStatus;
import tn.esprit.educonnect.clubservice.repository.OutboxEventRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxEventDispatcherTests {
    @Mock
    OutboxEventRepository outboxEventRepository;

    @Mock
    OutboxEventPublisher outboxEventPublisher;

    @InjectMocks
    OutboxEventDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(dispatcher, "retryDelayMs", 30_000L);
        ReflectionTestUtils.setField(dispatcher, "maxRetries", 10);
    }

    @Test
    void marksEventSentAfterBrokerConfirmation() {
        OutboxEvent event = pendingEvent();
        when(outboxEventRepository.findById(1L)).thenReturn(Optional.of(event));

        dispatcher.dispatch(1L);

        verify(outboxEventPublisher).publish(event);
        verify(outboxEventRepository).save(event);
        assertEquals(OutboxEventStatus.SENT, event.getStatus());
        assertNotNull(event.getSentAt());
    }

    @Test
    void schedulesRetryWhenBrokerConfirmationFails() {
        OutboxEvent event = pendingEvent();
        when(outboxEventRepository.findById(1L)).thenReturn(Optional.of(event));
        doThrow(new AmqpException("indisponible"))
                .when(outboxEventPublisher).publish(event);

        dispatcher.dispatch(1L);

        assertEquals(OutboxEventStatus.PENDING, event.getStatus());
        assertEquals(1, event.getAttemptCount());
        assertTrue(event.getNextAttemptAt().isAfter(LocalDateTime.now()));
        verify(outboxEventRepository).save(any(OutboxEvent.class));
    }

    private OutboxEvent pendingEvent() {
        OutboxEvent event = OutboxEvent.pending(12L, 7L, 99L, LocalDateTime.now());
        event.setId(1L);
        return event;
    }
}
