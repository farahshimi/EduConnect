package tn.esprit.educonnect.examservice.config;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tn.esprit.educonnect.examservice.entity.Examen;
import tn.esprit.educonnect.examservice.enumeration.TypeExamen;
import tn.esprit.educonnect.examservice.repository.ExamenRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Jeu de données de démonstration, strictement réservé au profil dev et
 * désactivé par défaut ({@code educonnect.seed.enabled=false}).
 */
@Component
@Profile("dev")
@ConditionalOnProperty(name = "educonnect.seed.enabled", havingValue = "true")
@RequiredArgsConstructor
public class DevDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final ExamenRepository examenRepository;

    @Override
    public void run(String... args) {
        if (examenRepository.count() > 0) {
            return;
        }

        LocalDate dansUneSemaine = LocalDate.now().plusDays(7);
        List<Examen> examens = List.of(
                Examen.builder()
                        .matiere("Architecture des microservices")
                        .dateExamen(dansUneSemaine)
                        .heureDebut(LocalTime.of(9, 0))
                        .dureeMinutes(120)
                        .salle("Amphi A")
                        .classe("GL3-A")
                        .typeExamen(TypeExamen.PARTIEL)
                        .build(),
                Examen.builder()
                        .matiere("Bases de données avancées")
                        .dateExamen(dansUneSemaine)
                        .heureDebut(LocalTime.of(14, 0))
                        .dureeMinutes(90)
                        .salle("Salle B12")
                        .classe("GL3-A")
                        .typeExamen(TypeExamen.FINAL)
                        .build(),
                Examen.builder()
                        .matiere("Angular et applications web")
                        .dateExamen(dansUneSemaine.plusDays(2))
                        .heureDebut(LocalTime.of(10, 0))
                        .dureeMinutes(120)
                        .salle("Salle C05")
                        .classe("GL3-B")
                        .typeExamen(TypeExamen.RATTRAPAGE)
                        .build()
        );

        examenRepository.saveAll(examens);
        log.info("{} examens de démonstration créés (profil dev).", examens.size());
    }
}
