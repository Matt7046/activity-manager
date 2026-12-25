package com.common.configurations.rabbitmq;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class RabbitMQProducer {

    @Autowired
    private RabbitTemplate template; 

    public void sendMessage(String exchange, String routingKey, Object message) {
        template.convertAndSend(exchange, routingKey, message);
    }

}