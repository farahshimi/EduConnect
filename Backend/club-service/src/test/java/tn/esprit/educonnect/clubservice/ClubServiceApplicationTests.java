package tn.esprit.educonnect.clubservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:8180/realms/educonnect",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8180/realms/educonnect/protocol/openid-connect/certs",
        "educonnect.rabbitmq.exchange=educonnect.events",
        "educonnect.rabbitmq.adhesion-routing-key=adhesion.acceptee",
        "educonnect.rabbitmq.adhesion-queue=club.adhesion.accepted",
        "educonnect.rabbitmq.adhesion-dlq=club.adhesion.accepted.dlq",
        "educonnect.rabbitmq.dlx=educonnect.dlx",
        "educonnect.rabbitmq.adhesion-dlq-routing-key=club.adhesion.accepted"
})
class ClubServiceApplicationTests {
    @Test
    void contextLoads() {
    }
}
