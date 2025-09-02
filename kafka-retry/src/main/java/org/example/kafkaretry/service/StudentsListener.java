package org.example.kafkaretry.service;


import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.example.kafkaretry.model.Student;
import org.example.kafkaretry.util.KafkaPublishers;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class StudentsListener {

  private final StudentProcessor processor;
  private final KafkaPublishers publishers;
  private final int defaultRetries;

  public StudentsListener(StudentProcessor processor,
                          KafkaPublishers publishers,
                          @Value("${students.validation.min-age}") int minAge) {
    this.processor = processor;
    this.publishers = publishers;
    this.defaultRetries = 10; // default if producer didn't set it
  }

  @KafkaListener(topics = "${students.topics.main}", containerFactory = "studentListenerFactory")
  public void onMessage(ConsumerRecord<String, Student> record, Acknowledgment ack) {
    try {
      Student s = record.value();
      if (s.getRetriesLeft() == 0) s.setRetriesLeft(defaultRetries);

      if (processor.isValid(s)) {
        processor.process(s);
      } else {
        //processor.decrement(s);
        publishers.toRetry(s);
      }

      ack.acknowledge();
    } catch (Exception e) {
      // optional: log & DO NOT ack to let Kafka redeliver, or decide to send to retry
      // To strictly follow "manual retry only", you might also route to retry here.
      ack.acknowledge(); // prevent poison-pill loops on unexpected exceptions
    }
  }
}