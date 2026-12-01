package tn.esprit.educonnect.clubservice.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ClubStatsResponse {
    private long nombreClubs;
    private long clubsActifs;
    private long nombreDemandes;
    private long adhesionsAcceptees;
    private double tauxAdhesion;
}
