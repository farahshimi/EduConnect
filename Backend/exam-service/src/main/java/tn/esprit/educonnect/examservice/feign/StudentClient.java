package tn.esprit.educonnect.examservice.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.educonnect.examservice.dto.DossierAcademiqueDto;
import tn.esprit.educonnect.examservice.dto.EtudiantDto;

import java.util.List;

/**
 * Client OpenFeign vers le Student Service (MS2).
 *
 */
@FeignClient(name = "student-service", contextId = "studentClient")
public interface StudentClient {

    @GetMapping("/api/etudiants/{id}")
    EtudiantDto getEtudiant(@PathVariable("id") Long id);

    @GetMapping("/api/etudiants/{id}/dossier")
    DossierAcademiqueDto getDossier(@PathVariable("id") Long id);

    @GetMapping("/api/etudiants")
    List<EtudiantDto> getAllEtudiants();
}
