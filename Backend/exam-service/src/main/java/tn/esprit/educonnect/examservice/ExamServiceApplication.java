package tn.esprit.educonnect.examservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Point d'entrée du microservice MS3 - Exam Service.
 *
 * Port par défaut : 8083.
 * Base de données : H2.
 */
@SpringBootApplication
@EnableFeignClients
@EnableScheduling
public class ExamServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ExamServiceApplication.class, args);
    }
}
