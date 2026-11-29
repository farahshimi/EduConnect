package tn.esprit.educonnect.examservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.educonnect.examservice.enumeration.TypeExamen;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Examen planifié pour une matière, une classe et une salle données.
 */
@Entity
@Table(
        name = "examens",
        indexes = {
                @Index(name = "idx_examen_date", columnList = "date_examen"),
                @Index(name = "idx_examen_salle_date", columnList = "salle,date_examen"),
                @Index(name = "idx_examen_classe", columnList = "classe"),
                @Index(name = "idx_examen_matiere", columnList = "matiere")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Examen {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idExamen;

    @Column(name = "matiere", nullable = false, length = 120)
    private String matiere;

    @Column(name = "date_examen", nullable = false)
    private LocalDate dateExamen;

    @Column(name = "heure_debut", nullable = false)
    private LocalTime heureDebut;

    @Column(name = "duree_minutes", nullable = false)
    private Integer dureeMinutes;

    @Column(name = "salle", nullable = false, length = 60)
    private String salle;

    @Column(name = "classe", nullable = false, length = 60)
    private String classe;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_examen", nullable = false, length = 20)
    private TypeExamen typeExamen;
}
