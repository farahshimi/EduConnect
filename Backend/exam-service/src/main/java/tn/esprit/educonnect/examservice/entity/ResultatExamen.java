package tn.esprit.educonnect.examservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.educonnect.examservice.enumeration.StatutPublication;

import java.time.LocalDate;

/**
 * Résultat d'un étudiant à un examen.
 *
 * <p>La référence à l'étudiant est un identifiant métier externe (etudiantId)
 * provenant du Student Service. Aucune clé étrangère SQL n'est créée vers la
 * base du MS2.</p>
 */
@Entity
@Table(
        name = "resultats_examen",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_resultat_examen_etudiant",
                columnNames = {"examen_id", "etudiant_id"}
        ),
        indexes = {
                @Index(name = "idx_resultat_etudiant", columnList = "etudiant_id"),
                @Index(name = "idx_resultat_statut", columnList = "statut_publication")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResultatExamen {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idResultat;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "examen_id", nullable = false)
    private Examen examen;

    @Column(name = "etudiant_id", nullable = false)
    private Long etudiantId;

    @Column(name = "note", nullable = false)
    private Double note;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_publication", nullable = false, length = 20)
    @Builder.Default
    private StatutPublication statutPublication = StatutPublication.NON_PUBLIE;

    @Column(name = "date_publication")
    private LocalDate datePublication;
}
