package tn.esprit.internshipservice.entity;

import jakarta.persistence.*;
import lombok.*;
import tn.esprit.internshipservice.enums.StatutCandidature;

import java.time.LocalDate;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CandidatureStage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idCandidature;

    private Long etudiantId;
    private LocalDate dateCandidature;
    private String cvUrl;

    @Enumerated(EnumType.STRING)
    private StatutCandidature statut = StatutCandidature.EN_ATTENTE;

    @ManyToOne
    @JoinColumn(name = "offre_id")
    private OffreStage offreStage;
}