package tn.esprit.educonnect.clubservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(
    name = "adhesions",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_adhesion_club_etudiant",
        columnNames = {"club_id", "etudiant_id"}
    )
)
@Getter
@Setter
@NoArgsConstructor
public class Adhesion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idAdhesion;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "club_id", nullable = false)
    @NotNull
    private Club club;

    @Column(name = "etudiant_id", nullable = false)
    @NotNull
    private Long etudiantId;

    @Column(nullable = false)
    private LocalDate dateDemande;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutAdhesion statut = StatutAdhesion.EN_ATTENTE;

    @PrePersist
    void initializeDefaults() {
        if (dateDemande == null) {
            dateDemande = LocalDate.now();
        }
        if (statut == null) {
            statut = StatutAdhesion.EN_ATTENTE;
        }
    }
}
