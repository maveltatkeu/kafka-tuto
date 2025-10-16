package com.kafka.sample.studentproducer;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class StudentProducer {
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String topic = "students-students"; // same as Connect output

    public StudentProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void send(Student student) {
        kafkaTemplate.send(topic, Integer.toString(student.getId()), student);
    }
}
