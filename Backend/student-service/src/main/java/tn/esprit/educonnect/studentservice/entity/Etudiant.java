
package tn.esprit.educonnect.studentservice.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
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

    @NotBlank(message = "Le matricule est obligatoire.")
    @Column(unique = true, nullable = false)
    @Size(max = 255)
    private String matricule;

    @NotBlank(message = "Le nom est obligatoire.")
    @Size(max = 255)
    private String nom;

    @NotBlank(message = "Le prénom est obligatoire.")
    @Size(max = 255)
    private String prenom;

    @NotBlank(message = "L'adresse e-mail est obligatoire.")
    @Email(message = "Saisissez une adresse e-mail valide.")
    @Column(unique = true, nullable = false)
    @Size(max = 255)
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
