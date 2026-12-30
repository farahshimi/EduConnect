package tn.esprit.educonnect.studentservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.educonnect.studentservice.dto.ExamenSummary;

import java.util.List;

@FeignClient(name = "exam-service", contextId = "examClient")
public interface ExamClient {

    @GetMapping("/api/examens")
    List<ExamenSummary> getByClass(
            @RequestParam("classe") String classe,
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization
    );
}
