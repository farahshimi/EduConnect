package tn.esprit.educonnect.examservice.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.educonnect.examservice.dto.ResultatResponse;
import tn.esprit.educonnect.examservice.entity.ResultatExamen;

import java.util.List;

/**
 * Conversion Entity &lt;-&gt; DTO pour les résultats.
 */
@Component
public class ResultatMapper {

    public ResultatResponse toResponse(ResultatExamen resultat) {
        return new ResultatResponse(
                resultat.getIdResultat(),
                resultat.getExamen().getIdExamen(),
                resultat.getExamen().getMatiere(),
                resultat.getExamen().getClasse(),
                resultat.getExamen().getDateExamen(),
                resultat.getEtudiantId(),
                resultat.getNote(),
                resultat.getStatutPublication(),
                resultat.getDatePublication()
        );
    }

    public List<ResultatResponse> toResponseList(List<ResultatExamen> resultats) {
        return resultats.stream().map(this::toResponse).toList();
    }
}
