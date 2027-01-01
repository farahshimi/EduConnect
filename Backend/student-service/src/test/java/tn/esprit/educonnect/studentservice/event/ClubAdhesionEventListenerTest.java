package tn.esprit.educonnect.studentservice.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import tn.esprit.educonnect.studentservice.entity.AdhesionAcceptee;
import tn.esprit.educonnect.studentservice.repository.AdhesionAccepteeRepository;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClubAdhesionEventListenerTest {

    @Mock
    private AdhesionAccepteeRepository repository;

    private final JsonMapper jsonMapper = JsonMapper.builder().findAndAddModules().build();

    @Test
    void storesAcceptedClubEventOnce() throws Exception {
        byte[] body = """
                {"adhesionId":12,"clubId":3,"etudiantId":7,"dateAcceptation":"2027-01-01T10:15:30"}
                """.strip().getBytes(StandardCharsets.UTF_8);
        String eventId = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(body));
        when(repository.existsById(eventId)).thenReturn(false);
        ClubAdhesionEventListener listener =
                new ClubAdhesionEventListener(jsonMapper, repository);

        listener.onAdhesionAcceptee(new Message(body));

        ArgumentCaptor<AdhesionAcceptee> captor =
                ArgumentCaptor.forClass(AdhesionAcceptee.class);
        verify(repository).save(captor.capture());
        AdhesionAcceptee saved = captor.getValue();
        assertEquals(eventId, saved.getEventId());
        assertEquals(12L, saved.getAdhesionId());
        assertEquals(3L, saved.getClubId());
        assertEquals(7L, saved.getEtudiantId());
        assertEquals(LocalDateTime.of(2027, 1, 1, 10, 15, 30),
                saved.getDateAcceptation());
    }

    @Test
    void ignoresRedeliveredEvent() throws Exception {
        byte[] body = """
                {"adhesionId":12,"clubId":3,"etudiantId":7,"dateAcceptation":"2027-01-01T10:15:30"}
                """.strip().getBytes(StandardCharsets.UTF_8);
        String eventId = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(body));
        when(repository.existsById(eventId)).thenReturn(true);
        ClubAdhesionEventListener listener =
                new ClubAdhesionEventListener(jsonMapper, repository);

        listener.onAdhesionAcceptee(new Message(body));

        verify(repository, never()).save(any(AdhesionAcceptee.class));
    }

    @Test
    void rejectsMalformedEventWithoutRequeue() {
        ClubAdhesionEventListener listener =
                new ClubAdhesionEventListener(jsonMapper, repository);

        assertThrows(
                AmqpRejectAndDontRequeueException.class,
                () -> listener.onAdhesionAcceptee(
                        new Message("{}".getBytes(StandardCharsets.UTF_8)))
        );

        verify(repository, never()).save(any(AdhesionAcceptee.class));
    }
}
