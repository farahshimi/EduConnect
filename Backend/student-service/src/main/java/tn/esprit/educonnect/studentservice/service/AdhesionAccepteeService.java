package tn.esprit.educonnect.studentservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tn.esprit.educonnect.studentservice.entity.AdhesionAcceptee;
import tn.esprit.educonnect.studentservice.repository.AdhesionAccepteeRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdhesionAccepteeService {

    private final EtudiantService etudiantService;
    private final AdhesionAccepteeRepository repository;

    public List<AdhesionAcceptee> getByEtudiant(Long etudiantId) {
        etudiantService.getById(etudiantId);
        return repository.findByEtudiantIdOrderByDateAcceptationDesc(etudiantId);
    }
}
