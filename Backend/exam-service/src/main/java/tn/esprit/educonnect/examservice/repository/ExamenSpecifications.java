package tn.esprit.educonnect.examservice.repository;

import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;
import tn.esprit.educonnect.examservice.entity.Examen;
import tn.esprit.educonnect.examservice.enumeration.TypeExamen;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Filtres dynamiques de recherche des examens.
 */
public final class ExamenSpecifications {

    private ExamenSpecifications() {
    }

    public static Specification<Examen> filtrer(
            String matiere,
            String classe,
            LocalDate dateExamen,
            TypeExamen typeExamen,
            String recherche
    ) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(matiere)) {
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("matiere")),
                        "%" + matiere.trim().toLowerCase(Locale.ROOT) + "%"
                ));
            }
            if (StringUtils.hasText(classe)) {
                predicates.add(criteriaBuilder.equal(
                        criteriaBuilder.lower(root.get("classe")),
                        classe.trim().toLowerCase(Locale.ROOT)
                ));
            }
            if (dateExamen != null) {
                predicates.add(criteriaBuilder.equal(root.get("dateExamen"), dateExamen));
            }
            if (typeExamen != null) {
                predicates.add(criteriaBuilder.equal(root.get("typeExamen"), typeExamen));
            }
            if (StringUtils.hasText(recherche)) {
                String motif = "%" + recherche.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(criteriaBuilder.or(
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("matiere")), motif),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("salle")), motif),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("classe")), motif)
                ));
            }

            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
