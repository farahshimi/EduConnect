package tn.esprit.educonnect.clubservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdhesionRequest {
    @NotNull
    private Long clubId;

    @NotNull
    private Long etudiantId;
}
