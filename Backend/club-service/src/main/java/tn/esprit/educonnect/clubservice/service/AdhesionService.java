package tn.esprit.educonnect.clubservice.service;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.educonnect.clubservice.client.StudentClient;
import tn.esprit.educonnect.clubservice.dto.AdhesionRequest;
import tn.esprit.educonnect.clubservice.entity.Adhesion;
import tn.esprit.educonnect.clubservice.entity.StatutAdhesion;
import tn.esprit.educonnect.clubservice.entity.StatutClub;
import tn.esprit.educonnect.clubservice.event.AdhesionAcceptedEvent;
import tn.esprit.educonnect.clubservice.exception.BadRequestException;
import tn.esprit.educonnect.clubservice.exception.ConflictException;
import tn.esprit.educonnect.clubservice.exception.ResourceNotFoundException;
import tn.esprit.educonnect.clubservice.exception.ServiceUnavailableException;
import tn.esprit.educonnect.clubservice.repository.AdhesionRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdhesionService {
    private final AdhesionRepository adhesionRepository;
    private final ClubService clubService;
    private final StudentClient studentClient;
    private final RabbitTemplate rabbitTemplate;

    @Value("${educonnect.rabbitmq.exchange}")
    private String exchange;

    @Value("${educonnect.rabbitmq.adhesion-routing-key}")
    private String routingKey;

    public List<Adhesion> getAll() {
        return adhesionRepository.findAll();
    }

    public Adhesion getById(Long id) {
        return adhesionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Adhesion introuvable: " + id));
    }

    public List<Adhesion> getByStudent(Long studentId) {
        return adhesionRepository.findByEtudiantId(studentId);
    }

    @Transactional
    public Adhesion request(AdhesionRequest request) {
        var club = clubService.getById(request.getClubId());

        if (adhesionRepository.existsByClub_IdClubAndEtudiantId(
                request.getClubId(), request.getEtudiantId())) {
            throw new ConflictException("Une adhesion existe deja pour cet etudiant dans ce club");
        }

        validateStudent(request.getEtudiantId());

        Adhesion adhesion = new Adhesion();
        adhesion.setClub(club);
        adhesion.setEtudiantId(request.getEtudiantId());
        return adhesionRepository.save(adhesion);
    }

    @Transactional
    public Adhesion updateStatus(Long id, StatutAdhesion status) {
        Adhesion adhesion = getById(id);

        if (status == null || status == StatutAdhesion.EN_ATTENTE) {
            throw new BadRequestException("Le statut doit etre ACCEPTEE ou REFUSEE");
        }

        if (status == StatutAdhesion.ACCEPTEE) {
            if (adhesion.getClub().getStatut() != StatutClub.ACTIF) {
                throw new BadRequestException("Le club doit etre actif");
            }
            validateStudent(adhesion.getEtudiantId());
            publishAcceptedEvent(adhesion);
        }

        adhesion.setStatut(status);
        return adhesionRepository.save(adhesion);
    }

    private void validateStudent(Long studentId) {
        try {
            studentClient.getStudent(studentId);
        } catch (FeignException.NotFound exception) {
            throw new BadRequestException("Etudiant invalide: " + studentId);
        } catch (FeignException exception) {
            throw new ServiceUnavailableException("Le service etudiants est indisponible");
        }
    }

    private void publishAcceptedEvent(Adhesion adhesion) {
        AdhesionAcceptedEvent event = new AdhesionAcceptedEvent(
                adhesion.getIdAdhesion(),
                adhesion.getClub().getIdClub(),
                adhesion.getEtudiantId(),
                LocalDateTime.now());
        rabbitTemplate.convertAndSend(exchange, routingKey, event);
    }
}
