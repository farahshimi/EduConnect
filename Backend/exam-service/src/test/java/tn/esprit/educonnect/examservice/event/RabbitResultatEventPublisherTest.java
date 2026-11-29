package tn.esprit.educonnect.examservice.event;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import tn.esprit.educonnect.examservice.entity.OutboxEvent;
import tn.esprit.educonnect.examservice.repository.OutboxEventRepository;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RabbitResultatEventPublisherTest {

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Mock
    private OutboxEventRepository outboxEventRepository;

    private RabbitResultatEventPublisher publisher;

    @BeforeEach
    void setUp() {
        publisher = new RabbitResultatEventPublisher(
                rabbitTemplate,
                outboxEventRepository,
                JsonMapper.builder().build()
        );
        ReflectionTestUtils.setField(publisher, "exchange", "educonnect.exchange");
        ReflectionTestUtils.setField(publisher, "routingKey", "resultat.publie");
        lenient().when(outboxEventRepository.save(any(OutboxEvent.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void publier_enregistreLOutboxEtEnvoieLEvenement() {
        ResultatPublieEvent evenement = evenement("evt-1", 5L, 10L);

        publisher.publier(evenement);

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxEventRepository, times(2)).save(captor.capture());
        OutboxEvent outbox = captor.getValue();

        assertThat(outbox.getId()).isEqualTo("evt-1");
        assertThat(outbox.getType()).isEqualTo("ResultatPublie");
        assertThat(outbox.getPayload()).contains("\"idResultat\":5");
        assertThat(outbox.getPayload()).contains("\"etudiantId\":10");
        assertThat(outbox.getPayload()).contains("\"matiere\":\"Architecture\"");
        assertThat(outbox.getSentAt()).isNotNull();
        assertThat(outbox.getAttempts()).isEqualTo(1);
        assertThat(outbox.getLastError()).isNull();

        verify(rabbitTemplate).convertAndSend(
                eq("educonnect.exchange"),
                eq("resultat.publie"),
                anyString(),
                any(MessagePostProcessor.class)
        );
    }

    @Test
    void publier_neBloquePasSiRabbitEstIndisponible() {
        ResultatPublieEvent evenement = evenement("evt-2", 6L, 11L);
        doThrow(new AmqpException("RabbitMQ indisponible"))
                .when(rabbitTemplate)
                .convertAndSend(anyString(), anyString(), anyString(), any(MessagePostProcessor.class));

        publisher.publier(evenement);

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxEventRepository, times(2)).save(captor.capture());
        OutboxEvent outbox = captor.getValue();

        assertThat(outbox.getSentAt()).isNull();
        assertThat(outbox.getAttempts()).isEqualTo(1);
        assertThat(outbox.getLastError()).contains("RabbitMQ indisponible");
    }

    @Test
    void reenvoyerEvenementsEnAttente_reenvoieLesEvenementsNonAcquittes() {
        OutboxEvent enAttente = OutboxEvent.builder()
                .id("evt-3")
                .type("ResultatPublie")
                .payload("{}")
                .createdAt(LocalDateTime.now().minusMinutes(5))
                .attempts(1)
                .lastError("timeout")
                .build();
        when(outboxEventRepository.findTop50BySentAtIsNullOrderByCreatedAtAsc())
                .thenReturn(List.of(enAttente));

        publisher.reenvoyerEvenementsEnAttente();

        verify(rabbitTemplate).convertAndSend(
                eq("educonnect.exchange"),
                eq("resultat.publie"),
                eq("{}"),
                any(MessagePostProcessor.class)
        );
        assertThat(enAttente.getSentAt()).isNotNull();
        assertThat(enAttente.getAttempts()).isEqualTo(2);
        assertThat(enAttente.getLastError()).isNull();
    }

    @Test
    void reenvoyerEvenementsEnAttente_sansEvenement_neFaitRien() {
        when(outboxEventRepository.findTop50BySentAtIsNullOrderByCreatedAtAsc()).thenReturn(List.of());

        publisher.reenvoyerEvenementsEnAttente();

        verify(rabbitTemplate, times(0)).convertAndSend(
                anyString(), anyString(), any(), any(MessagePostProcessor.class));
    }

    private ResultatPublieEvent evenement(String eventId, Long idResultat, Long etudiantId) {
        return new ResultatPublieEvent(
                eventId,
                idResultat,
                1L,
                etudiantId,
                "Architecture",
                "GL3-A",
                14.5,
                LocalDate.of(2026, 12, 20),
                LocalDateTime.now()
        );
    }
}
