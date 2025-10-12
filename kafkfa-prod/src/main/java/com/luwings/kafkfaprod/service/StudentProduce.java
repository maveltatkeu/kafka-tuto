package com.luwings.kafkfaprod.service;

import com.luwings.kafkfaprod.model.Student;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
public class StudentProduce {

  String topic = "students";

  @Autowired
  private KafkaTemplate<String, Student> kafkaTemplate;

  public void send(Student student) {
    CompletableFuture<SendResult<String, Student>> future = kafkaTemplate.send(topic, student);
    future.whenComplete((r, e) -> {
      if (e != null) {
        log.error("Failed to send student message", e);
      } else {
        log.info("Message sent to topic {}, Data: {}", topic, student.toString());
      }
    });
  }


}
