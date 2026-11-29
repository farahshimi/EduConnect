package tn.esprit.educonnect.clubservice.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tn.esprit.educonnect.clubservice.entity.Club;
import tn.esprit.educonnect.clubservice.exception.ConflictException;
import tn.esprit.educonnect.clubservice.repository.AdhesionRepository;
import tn.esprit.educonnect.clubservice.repository.ClubRepository;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClubServiceTests {
    @Mock
    ClubRepository clubRepository;

    @Mock
    AdhesionRepository adhesionRepository;

    @InjectMocks
    ClubService clubService;

    @Test
    void rejectsDuplicateClubName() {
        Club club = new Club();
        club.setNom("Robotics");
        club.setDescription("Robotique");
        club.setCategorie("TECH");
        when(clubRepository.existsByNomIgnoreCase("Robotics")).thenReturn(true);

        assertThrows(ConflictException.class, () -> clubService.create(club));
    }
}
