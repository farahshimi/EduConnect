package tn.esprit.internshipservice.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    @Bean
    public TopicExchange educonnectExchange() {
        return new TopicExchange(
                "educonnect.exchange", true, false
        );
    }

    @Bean
    public Queue stageQueue() {
        return QueueBuilder
                .durable("analytics.stage.queue")
                .build();
    }

    @Bean
    public Binding stageBinding(
            Queue stageQueue,
            TopicExchange educonnectExchange
    ) {
        return BindingBuilder.bind(stageQueue)
                .to(educonnectExchange)
                .with("stage.cree");
    }
}