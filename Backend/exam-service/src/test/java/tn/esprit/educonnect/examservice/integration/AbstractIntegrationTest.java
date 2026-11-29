package tn.esprit.educonnect.examservice.integration;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tn.esprit.educonnect.examservice.client.StudentClient;
import tn.esprit.educonnect.examservice.client.dto.DossierAcademiqueDto;
import tn.esprit.educonnect.examservice.client.dto.EtudiantDto;
import tn.esprit.educonnect.examservice.entity.Examen;
import tn.esprit.educonnect.examservice.entity.ResultatExamen;
import tn.esprit.educonnect.examservice.enumeration.StatutPublication;
import tn.esprit.educonnect.examservice.enumeration.TypeExamen;
import tn.esprit.educonnect.examservice.event.ResultatEventPublisher;
import tn.esprit.educonnect.examservice.repository.ExamenRepository;
import tn.esprit.educonnect.examservice.repository.OutboxEventRepository;
import tn.esprit.educonnect.examservice.repository.ResultatExamenRepository;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/**
 * Base des tests d'intégration HTTP du MS3.
 *
 * <p>Le Student Service (MS2) et RabbitMQ sont remplacés par des doubles afin
 * que la suite soit autonome. Les règles de sécurité, la validation, la
 * persistance H2 et les contrôleurs restent réellement exercés.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    protected static final LocalDate DATE_EXAMEN = LocalDate.of(2026, 12, 15);

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JsonMapper jsonMapper;

    @Autowired
    protected ExamenRepository examenRepository;

    @Autowired
    protected ResultatExamenRepository resultatExamenRepository;

    @Autowired
    protected OutboxEventRepository outboxEventRepository;

    @MockitoBean
    protected StudentClient studentClient;

    @MockitoBean
    protected ResultatEventPublisher resultatEventPublisher;

    @BeforeEach
    void initialiserContexte() {
        outboxEventRepository.deleteAll();
        resultatExamenRepository.deleteAll();
        examenRepository.deleteAll();

        lenient().when(studentClient.getEtudiant(anyLong()))
                .thenAnswer(invocation -> etudiant(invocation.getArgument(0)));
        lenient().when(studentClient.getDossier(anyLong()))
                .thenAnswer(invocation -> dossier(invocation.getArgument(0)));
    }

    protected RequestPostProcessor enseignant() {
        return jwt()
                .authorities(new SimpleGrantedAuthority("ROLE_ENSEIGNANT"))
                .jwt(jwt -> jwt
                        .subject("prof.dev")
                        .claim("preferred_username", "prof.dev"));
    }

    protected RequestPostProcessor admin() {
        return jwt()
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                .jwt(jwt -> jwt
                        .subject("admin.dev")
                        .claim("preferred_username", "admin.dev"));
    }

    protected RequestPostProcessor etudiant(Long etudiantId, String classe) {
        return jwt()
                .authorities(new SimpleGrantedAuthority("ROLE_ETUDIANT"))
                .jwt(jwt -> jwt
                        .subject("student-" + etudiantId)
                        .claim("preferred_username", "student-" + etudiantId)
                        .claim("etudiantId", etudiantId)
                        .claim("classe", classe));
    }

    protected Examen creerExamen(
            String matiere,
            String salle,
            String classe,
            LocalTime heureDebut,
            int dureeMinutes,
            TypeExamen typeExamen
    ) {
        return examenRepository.save(Examen.builder()
                .matiere(matiere)
                .dateExamen(DATE_EXAMEN)
                .heureDebut(heureDebut)
                .dureeMinutes(dureeMinutes)
                .salle(salle)
                .classe(classe)
                .typeExamen(typeExamen)
                .build());
    }

    protected ResultatExamen creerResultat(
            Examen examen,
            Long etudiantId,
            double note,
            StatutPublication statut
    ) {
        ResultatExamen resultat = ResultatExamen.builder()
                .examen(examen)
                .etudiantId(etudiantId)
                .note(note)
                .statutPublication(statut)
                .build();
        if (statut == StatutPublication.PUBLIE) {
            resultat.setDatePublication(LocalDate.of(2026, 12, 20));
        }
        return resultatExamenRepository.save(resultat);
    }

    protected String examenJson(
            String matiere,
            String salle,
            String classe,
            String heureDebut,
            int dureeMinutes,
            String typeExamen
    ) {
        return """
                {
                  "matiere": "%s",
                  "dateExamen": "%s",
                  "heureDebut": "%s",
                  "dureeMinutes": %d,
                  "salle": "%s",
                  "classe": "%s",
                  "typeExamen": "%s"
                }
                """.formatted(matiere, DATE_EXAMEN, heureDebut, dureeMinutes, salle, classe, typeExamen);
    }

    protected String resultatJson(Long examenId, Long etudiantId, double note) {
        return """
                {
                  "examenId": %d,
                  "etudiantId": %d,
                  "note": %s
                }
                """.formatted(examenId, etudiantId, note);
    }

    private EtudiantDto etudiant(Long id) {
        return new EtudiantDto(
                id,
                "MAT-" + id,
                "Ben Ali",
                "Sara",
                "etudiant" + id + "@educonnect.tn",
                "0600000000",
                LocalDate.of(2003, 5, 12),
                "kc-" + id
        );
    }

    private DossierAcademiqueDto dossier(Long id) {
        return new DossierAcademiqueDto(
                id,
                "3",
                "Génie Logiciel",
                "GL3-A",
                "2025-2026",
                "ACTIF",
                etudiant(id)
        );
    }
}
