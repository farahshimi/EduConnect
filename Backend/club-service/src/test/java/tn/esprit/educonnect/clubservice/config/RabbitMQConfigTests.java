package tn.esprit.educonnect.clubservice.config;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RabbitMQConfigTests {
    @Test
    void configuresMainQueueWithDeadLetterRouting() {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(
                    new MapPropertySource("rabbitmq-test", Map.of(
                            "educonnect.rabbitmq.exchange", "educonnect.events",
                            "educonnect.rabbitmq.adhesion-queue", "club.adhesion.accepted",
                            "educonnect.rabbitmq.adhesion-dlq", "club.adhesion.accepted.dlq",
                            "educonnect.rabbitmq.dlx", "educonnect.dlx",
                            "educonnect.rabbitmq.adhesion-routing-key", "adhesion.acceptee",
                            "educonnect.rabbitmq.adhesion-dlq-routing-key",
                            "club.adhesion.accepted")));
            context.register(RabbitMQConfig.class);
            context.refresh();

            Queue queue = context.getBean("adhesionAcceptedQueue", Queue.class);

            assertEquals("educonnect.dlx",
                    queue.getArguments().get("x-dead-letter-exchange"));
            assertEquals("club.adhesion.accepted",
                    queue.getArguments().get("x-dead-letter-routing-key"));
        }
    }
}
