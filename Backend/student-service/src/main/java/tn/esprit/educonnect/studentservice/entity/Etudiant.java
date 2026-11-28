
package tn.esprit.educonnect.studentservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDate;

@Entity
@Table(name = "etudiants")
@Getter
@Setter
@NoArgsConstructor
public class Etudiant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idEtudiant;

    @Column(unique = true, nullable = false)
    private String matricule;

    private String nom;

    private String prenom;

    @Column(unique = true, nullable = false)
    private String email;

    private String telephone;

    private LocalDate dateNaissance;

    private String keycloakId;
    @JsonIgnore
    @OneToOne(
            mappedBy = "etudiant",
            cascade = CascadeType.REMOVE,
            orphanRemoval = true
    )
    private DossierAcademique dossierAcademique;

}
