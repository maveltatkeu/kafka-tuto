package com.example.producer;

import com.example.avro.Student;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.CommandLineRunner;

@SpringBootApplication
public class StudentProducerApplication {
    public static void main(String[] args) {
        SpringApplication.run(StudentProducerApplication.class, args);
    }

    @Bean
    public CommandLineRunner demoRunner(StudentProducer producer) {
        return args -> {
            // Example: send a test student
            Student s = Student.newBuilder()
                .setId(999)
                .setName("Demo Student")
                .setEmail("demo@example.com")
                .setMajor("Demo")
                .setGpa(4.0)
                .setCreatedAt("2025-10-14T00:00:00Z")
                .build();
            producer.send(s);
            System.out.println("Sent demo student with id=999");
        };
    }
}


