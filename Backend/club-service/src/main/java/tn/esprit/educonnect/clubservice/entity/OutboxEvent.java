package tn.esprit.educonnect.clubservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "club_outbox")
@Getter
@Setter
@NoArgsConstructor
public class OutboxEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false)
    private Long adhesionId;

    @Column(nullable = false)
    private Long clubId;

    @Column(nullable = false)
    private Long etudiantId;

    @Column(nullable = false)
    private LocalDateTime dateAcceptation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OutboxEventStatus status;

    @Column(nullable = false)
    private int attemptCount;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime nextAttemptAt;

    private LocalDateTime sentAt;

    @Column(length = 2000)
    private String lastError;

    @PrePersist
    void initializeDefaults() {
        LocalDateTime now = LocalDateTime.now();
        if (status == null) {
            status = OutboxEventStatus.PENDING;
        }
        if (createdAt == null) {
            createdAt = now;
        }
        if (nextAttemptAt == null) {
            nextAttemptAt = now;
        }
    }

    public static OutboxEvent pending(
            Long adhesionId,
            Long clubId,
            Long etudiantId,
            LocalDateTime dateAcceptation) {
        OutboxEvent event = new OutboxEvent();
        event.setEventType("AdhesionAcceptedEvent");
        event.setAdhesionId(adhesionId);
        event.setClubId(clubId);
        event.setEtudiantId(etudiantId);
        event.setDateAcceptation(dateAcceptation);
        event.setStatus(OutboxEventStatus.PENDING);
        event.setAttemptCount(0);
        event.setCreatedAt(LocalDateTime.now());
        event.setNextAttemptAt(event.getCreatedAt());
        return event;
    }
}
