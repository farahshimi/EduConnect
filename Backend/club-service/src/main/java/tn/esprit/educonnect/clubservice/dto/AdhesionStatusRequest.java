package tn.esprit.educonnect.clubservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import tn.esprit.educonnect.clubservice.entity.StatutAdhesion;

@Getter
@Setter
public class AdhesionStatusRequest {
    @NotNull
    private StatutAdhesion statut;
}
