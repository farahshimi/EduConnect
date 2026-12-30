package tn.esprit.educonnect.studentservice.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.educonnect.studentservice.client.ExamClient;
import tn.esprit.educonnect.studentservice.dto.EtudiantExamensResponse;
import tn.esprit.educonnect.studentservice.dto.ExamenSummary;
import tn.esprit.educonnect.studentservice.entity.DossierAcademique;
import tn.esprit.educonnect.studentservice.exception.ExamServiceUnavailableException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EtudiantExamensService {

    private final EtudiantService etudiantService;
    private final DossierAcademiqueService dossierService;
    private final ExamClient examClient;

    public EtudiantExamensResponse getExamens(Long etudiantId, String authorization) {
        etudiantService.getById(etudiantId);
        DossierAcademique dossier = dossierService.getByEtudiant(etudiantId);
        if (dossier.getClasse() == null || dossier.getClasse().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le dossier académique ne contient pas de classe."
            );
        }

        try {
            List<ExamenSummary> examens = examClient.getByClass(dossier.getClasse(), authorization);
            return new EtudiantExamensResponse(etudiantId, dossier.getClasse(), examens);
        } catch (FeignException exception) {
            if (exception.status() == HttpStatus.UNAUTHORIZED.value()
                    || exception.status() == HttpStatus.FORBIDDEN.value()) {
                throw new ResponseStatusException(
                        HttpStatus.valueOf(exception.status()),
                        "Exam Service a refusé l'accès à la liste des examens.",
                        exception
                );
            }
            throw new ExamServiceUnavailableException(
                    "Impossible de récupérer les examens de cette classe depuis Exam Service.",
                    exception
            );
        }
    }
}
