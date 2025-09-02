package org.example.kafkaretry.service;


import lombok.extern.slf4j.Slf4j;
import org.example.kafkaretry.model.Student;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
public class StudentProcessor {

  private static AtomicInteger counter = new AtomicInteger(50);

  @Value("${students.validation.min-age}")
  private int minAge;

  /**
   * business validation
   */
  public boolean isValid(Student s) {
    log.info("Counter = {}",counter.get());
    return s != null && s.getAge() >= counter.get();
  }

  /**
   * do the real work (idempotent recommended)
   */
  public void process(Student s) {
    log.info("[DEBUG] Student: [{} - {}] is valid",s.getId(),s.getName());
    // implement your processing logic
    // make it idempotent using s.getId() as the idempotency key
  }

  public Student decrement(Student s) {
    s.setRetriesLeft(Math.max(0, s.getRetriesLeft() - 1));
    return s;
  }

  @Scheduled(cron = "${students.retry.update-cron}")
  public void updateAge() {
      counter.set(ThreadLocalRandom.current().nextInt(5, 195));
  }
}
