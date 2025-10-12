package com.luwings.kafkfaprod.controller;

import com.luwings.kafkfaprod.model.Student;
import com.luwings.kafkfaprod.service.StudentProduce;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/v1/students")
public class StudentController {

  @Autowired
  private StudentProduce studentProduce;

  @PostMapping
  public ResponseEntity<Student> sendStudent(@RequestBody Student student) {

    try {
      var mark = student.getMark() % 20;
      student.setMark(mark);
      studentProduce.send(student);
      log.info("Send Data");
      return ResponseEntity.ok(student);
    } catch (Exception e) {
      log.error("Send Data Error");
      return ResponseEntity.badRequest().build();
    }
  }
}
