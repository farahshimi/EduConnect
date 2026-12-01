package tn.esprit.educonnect.clubservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "student-service")
public interface StudentClient {
    @GetMapping("/api/etudiants/{id}")
    Object getStudent(@PathVariable("id") Long id);
}
