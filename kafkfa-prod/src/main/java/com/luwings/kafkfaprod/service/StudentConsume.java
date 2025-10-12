package com.luwings.kafkfaprod.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.luwings.kafkfaprod.model.Student;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class StudentConsume {

  @KafkaListener(topics = "students",
      groupId = "stud-gp",
      containerFactory = "")
  public void consumeStudents(
      Student student,
      @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
      @Header(KafkaHeaders.OFFSET) long offset) throws JsonProcessingException {
    log.info("Received: {} from {} offset {}", student.toString(), topic, offset);
    if (student != null && student.getMark() >= 10) {
      log.info("Result: SUCCED. {}", student);
    } else {
      log.info("Result: FAILED. {}", student);
    }
  }
}
