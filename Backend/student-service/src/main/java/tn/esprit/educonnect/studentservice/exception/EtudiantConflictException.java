package tn.esprit.educonnect.studentservice.exception;

import lombok.Getter;

@Getter
public class EtudiantConflictException extends RuntimeException {

    private final String code;

    public EtudiantConflictException(String code, String message) {
        super(message);
        this.code = code;
    }
}
