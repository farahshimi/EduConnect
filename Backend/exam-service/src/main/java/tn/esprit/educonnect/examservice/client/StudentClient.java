package tn.esprit.educonnect.examservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.educonnect.examservice.client.dto.DossierAcademiqueDto;
import tn.esprit.educonnect.examservice.client.dto.EtudiantDto;

import java.util.List;

/**
 * Client OpenFeign vers le Student Service (MS2).
 *
 * <p>Endpoints réellement exposés par le MS2 (vérifiés dans le code source) :</p>
 * <ul>
 *   <li>GET /api/etudiants</li>
 *   <li>GET /api/etudiants/{id}</li>
 *   <li>GET /api/etudiants/matricule/{matricule}</li>
 *   <li>GET /api/etudiants/{id}/dossier</li>
 * </ul>
 *
 * <p>En développement, l'URL directe est configurée par
 * {@code educonnect.student-service.url}. Laisser cette propriété vide pour
 * utiliser Eureka + Spring Cloud LoadBalancer.</p>
 */
@FeignClient(
        name = "student-service",
        url = "${educonnect.student-service.url:}",
        contextId = "studentClient"
)
public interface StudentClient {

    @GetMapping("/api/etudiants/{id}")
    EtudiantDto getEtudiant(@PathVariable("id") Long id);

    @GetMapping("/api/etudiants/{id}/dossier")
    DossierAcademiqueDto getDossier(@PathVariable("id") Long id);

    @GetMapping("/api/etudiants")
    List<EtudiantDto> getAllEtudiants();
}
