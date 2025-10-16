package com.example.consumer;

import com.example.avro.Student;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@SpringBootApplication
public class StudentConsumerApplication {
    public static void main(String[] args) {
        SpringApplication.run(StudentConsumerApplication.class, args);
    }
}

@Component
class StudentListener {
    @KafkaListener(topics = "students-students", groupId = "students-group")
    public void onMessage(Student student) {
        System.out.printf("Received student: id=%d name=%s email=%s major=%s gpa=%s\n",
                student.getId(), student.getName(), student.getEmail(),
                student.getMajor(), student.getGpa());
    }
}
