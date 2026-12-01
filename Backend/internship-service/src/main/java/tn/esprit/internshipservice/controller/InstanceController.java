
package tn.esprit.internshipservice.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InstanceController {

    @Value("${server.port}")
    private int port;

    @GetMapping("/api/instance")
    public String getInstance() {
        return "Internship Service running on port " + port;
    }
}
