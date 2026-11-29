
package tn.esprit.educonnect.studentservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "dossiers_academiques")
@Getter
@Setter
@NoArgsConstructor
public class DossierAcademique {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idDossier;

    private String niveau;

    private String specialite;

    private String classe;

    private String anneeUniversitaire;

    @Enumerated(EnumType.STRING)
    private StatutDossier statut;

    @OneToOne
    @JoinColumn(
            name = "etudiant_id",
            nullable = false,
            unique = true
    )
    private tn.esprit.educonnect.studentservice.entity.Etudiant etudiant;
}
