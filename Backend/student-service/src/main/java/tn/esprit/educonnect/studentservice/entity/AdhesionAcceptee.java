package tn.esprit.educonnect.studentservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "adhesions_club_acceptees")
@Getter
@Setter
@NoArgsConstructor
public class AdhesionAcceptee {

    @Id
    @Column(length = 64)
    private String eventId;

    @Column(nullable = false)
    private Long adhesionId;

    @Column(nullable = false)
    private Long clubId;

    @Column(nullable = false)
    private Long etudiantId;

    @Column(nullable = false)
    private LocalDateTime dateAcceptation;
}
