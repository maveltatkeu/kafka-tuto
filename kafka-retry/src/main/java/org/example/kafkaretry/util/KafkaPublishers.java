package org.example.kafkaretry.util;


import lombok.extern.slf4j.Slf4j;
import org.example.kafkaretry.model.Student;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class KafkaPublishers {

  private final KafkaTemplate<String, Student> template;
  private final String retryTopic;
  private final String dlqTopic;

  public KafkaPublishers(
      KafkaTemplate<String, Student> template,
      @Value("${students.topics.retry}") String retryTopic,
      @Value("${students.topics.dlq}") String dlqTopic) {
    this.template = template;
    this.retryTopic = retryTopic;
    this.dlqTopic = dlqTopic;
  }

  public void toRetry(Student s) {
    log.info("Sending student: [{}] to topic '{}', Retries-lef: {}", s.getName(),retryTopic,s.getRetriesLeft());
    template.send(retryTopic, s.getId(), s);
  }

  public void toDlq(Student s) {
    log.error("[ERROR] Sending student: [{}] to topic '{}'",s.getName(), dlqTopic);
    template.send(dlqTopic, s.getId(), s);
  }
}
