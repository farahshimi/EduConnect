package tn.esprit.educonnect.clubservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import tn.esprit.educonnect.clubservice.client.StudentClient;
import tn.esprit.educonnect.clubservice.entity.Adhesion;
import tn.esprit.educonnect.clubservice.entity.Club;
import tn.esprit.educonnect.clubservice.entity.OutboxEvent;
import tn.esprit.educonnect.clubservice.entity.StatutAdhesion;
import tn.esprit.educonnect.clubservice.entity.StatutClub;
import tn.esprit.educonnect.clubservice.event.OutboxEventCreatedEvent;
import tn.esprit.educonnect.clubservice.repository.AdhesionRepository;
import tn.esprit.educonnect.clubservice.repository.OutboxEventRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdhesionServiceTests {
    @Mock
    AdhesionRepository adhesionRepository;

    @Mock
    ClubService clubService;

    @Mock
    StudentClient studentClient;

    @Mock
    OutboxEventRepository outboxEventRepository;

    @Mock
    ApplicationEventPublisher applicationEventPublisher;

    @InjectMocks
    AdhesionService adhesionService;

    @Test
    void acceptedStatusCreatesOutboxEventInSameTransaction() {
        Club club = new Club();
        club.setIdClub(7L);
        club.setStatut(StatutClub.ACTIF);

        Adhesion adhesion = new Adhesion();
        adhesion.setIdAdhesion(12L);
        adhesion.setClub(club);
        adhesion.setEtudiantId(99L);

        when(adhesionRepository.findById(12L)).thenReturn(Optional.of(adhesion));
        when(adhesionRepository.save(any(Adhesion.class))).thenAnswer(
                invocation -> invocation.getArgument(0));
        when(outboxEventRepository.save(any(OutboxEvent.class))).thenAnswer(
                invocation -> {
                    OutboxEvent event = invocation.getArgument(0);
                    event.setId(44L);
                    return event;
                });

        Adhesion result = adhesionService.updateStatus(12L, StatutAdhesion.ACCEPTEE);

        assertEquals(StatutAdhesion.ACCEPTEE, result.getStatut());
        verify(outboxEventRepository).save(argThat(event ->
                event.getAdhesionId().equals(12L)
                        && event.getClubId().equals(7L)
                        && event.getEtudiantId().equals(99L)));
        ArgumentCaptor<Object> eventCaptor = ArgumentCaptor.forClass(Object.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        OutboxEventCreatedEvent event =
                assertInstanceOf(OutboxEventCreatedEvent.class, eventCaptor.getValue());
        assertEquals(44L, event.outboxEventId());
    }
}
