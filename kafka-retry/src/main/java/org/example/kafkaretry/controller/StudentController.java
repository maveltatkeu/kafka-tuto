package org.example.kafkaretry.controller;

import lombok.extern.slf4j.Slf4j;
import org.example.kafkaretry.model.Student;
import org.example.kafkaretry.util.CsvReaderUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/students")
public class StudentController {

  private final KafkaTemplate<String, Student> template;
  private final String mainTopic;

  public StudentController(
      KafkaTemplate<String, Student> template,
      @Value("${students.topics.main}") String mainTopic) {
    this.template = template;
    this.mainTopic = mainTopic;
  }

  @PostMapping("/publishSingle")
  public String publishStudent(@RequestBody Student student) {
    if (student.getRetriesLeft() == 0) {
      student.setRetriesLeft(10); // default retries if not provided
    }
    template.send(mainTopic, student.getId(), student);
    return "Published student " + student.getId() + " to topic " + mainTopic;
  }

  @PostMapping("/publishList")
  public ResponseEntity<?> publishEvents(@RequestBody Student student) {
    log.info(student.toString());
    try {
      List<Student> users = CsvReaderUtils.readDataFromCsv();
      users.parallelStream().forEach(usr -> template.send(mainTopic, usr.getId(), usr));
      return ResponseEntity.ok("Message published successfully");
    } catch (Exception exception) {
      return ResponseEntity.
          status(HttpStatus.INTERNAL_SERVER_ERROR)
          .build();
    }
  }
}