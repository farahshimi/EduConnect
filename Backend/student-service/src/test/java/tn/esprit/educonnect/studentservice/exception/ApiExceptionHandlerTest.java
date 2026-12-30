package tn.esprit.educonnect.studentservice.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void duplicateStudentResponseUsesHttp409AndStructuredMessage() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/etudiants");

        var response = handler.handleConflict(
                new EtudiantConflictException(
                        "MATRICULE_DUPLIQUE",
                        "Ce matricule est déjà attribué à un étudiant."
                ),
                request
        );

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("MATRICULE_DUPLIQUE", response.getBody().code());
        assertEquals("/api/etudiants", response.getBody().path());
    }
}
