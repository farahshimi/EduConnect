package tn.esprit.internshipservice.entity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import tn.esprit.internshipservice.enums.StatutOffre;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OffreStage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idOffre;

    private String titre;
    private String entreprise;

    @Column(length = 2000)
    private String description;

    private String domaine;
    private String localisation;
    private Integer dureeMois;
    private LocalDate dateLimite;

    @Enumerated(EnumType.STRING)
    private StatutOffre statut = StatutOffre.BROUILLON;

    @JsonIgnore
    @OneToMany(mappedBy = "offreStage")
    private List<CandidatureStage> candidatures = new ArrayList<>();
}