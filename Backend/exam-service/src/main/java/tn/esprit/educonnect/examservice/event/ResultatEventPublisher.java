package tn.esprit.educonnect.examservice.event;

/**
 * Contrat de publication des événements métier du Exam Service.
 */
public interface ResultatEventPublisher {

    /**
     * Publie un événement sans jamais bloquer la publication du résultat.
     */
    void publier(ResultatPublieEvent event);
}
