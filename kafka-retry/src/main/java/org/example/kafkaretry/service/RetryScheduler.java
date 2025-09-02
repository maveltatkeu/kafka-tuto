package org.example.kafkaretry.service;


import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.example.kafkaretry.model.Student;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.kafkaretry.util.KafkaPublishers;

import java.time.Duration;
import java.util.Collections;
import java.util.Properties;

@Component
public class RetryScheduler {

  private final StudentProcessor processor;
  private final KafkaPublishers publishers;
  private final ObjectMapper objectMapper = new ObjectMapper();
  private final String retryTopic;
  private final Consumer<String, String> consumer;

  public RetryScheduler(
      StudentProcessor processor,
      KafkaPublishers publishers,
      @Value("${spring.kafka.bootstrap-servers}") String bootstrap,
      @Value("${students.retry.group-id}") String groupId,
      @Value("${students.retry.max-poll-records}") int maxPollRecords,
      @Value("${students.topics.retry}") String retryTopic) {

    this.processor = processor;
    this.publishers = publishers;
    this.retryTopic = retryTopic;

    Properties props = new Properties();
    props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap);
    props.put(ConsumerConfig.GROUP_ID_CONFIG, groupId);
    props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
    props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest");
    props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
    props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
    props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, String.valueOf(maxPollRecords));

    this.consumer = new KafkaConsumer<>(props);
    this.consumer.subscribe(Collections.singletonList(retryTopic));
  }

  /**
   * runs every 10 seconds (configurable in application.yml)
   */
  @Scheduled(cron = "${students.retry.poll-cron}")
  public void pollRetry() {
    ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(1000));
    if (records.isEmpty()) return;

    try {
      for (ConsumerRecord<String, String> r : records) {
        Student s = objectMapper.readValue(r.value(), Student.class);

        if (processor.isValid(s)) {
          processor.process(s);
        } else {
          processor.decrement(s);
          if (s.getRetriesLeft() > 0) {
            publishers.toRetry(s);
          } else {
            publishers.toDlq(s);
          }
        }
      }
      consumer.commitSync();
    } catch (Exception e) {
      // If something catastrophic happens, don't commit so we can re-process next tick.
      // Consider logging/metrics/alerts here.
    }
  }
}
