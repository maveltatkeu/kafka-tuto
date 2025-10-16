package com.kafka.sample.studentproducer;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/students")
public class StudentController {
    private final StudentProducer producer;

    public StudentController(StudentProducer producer) {
        this.producer = producer;
    }

    @PostMapping
    public ResponseEntity<String> create(@RequestBody Map<String,Object> body) {
        Student s = Student.newBuilder()
            .setId(((Number)body.get("id")).intValue())
            .setName((String)body.get("name"))
            .setEmail((String)body.get("email"))
            .setMajor(body.get("major") == null ? null : (String)body.get("major"))
            .setGpa(body.get("gpa") == null ? null : ((Number)body.get("gpa")).doubleValue())
            .setCreatedAt(body.get("created_at") == null ? null : body.get("created_at").toString())
            .build();
        producer.send(s);
        return ResponseEntity.ok("sent");
    }
}
