package org.example.kafkaretry.config;


import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicsConfig {

  @Value("${students.topics.main}")
  private String mainTopic;

  @Value("${students.topics.retry}")
  private String retryTopic;

  @Value("${students.topics.dlq}")
  private String dlqTopic;

  @Bean
  public NewTopic studentsTopic() {
    return TopicBuilder.name(mainTopic)
        .partitions(3)
        .replicas(1)
        .build();
  }

  @Bean
  public NewTopic studentsRetryTopic() {
    return TopicBuilder.name(retryTopic)
        .partitions(3)
        .replicas(1)
        // optional: keep retry messages for longer than the 10s cadence
        .config("retention.ms", String.valueOf(24 * 60 * 60 * 1000)) // 1 day
        .build();
  }

  @Bean
  public NewTopic studentsDlqTopic() {
    return TopicBuilder.name(dlqTopic)
        .partitions(3)
        .replicas(1)
        // keep DLQ for manual inspection
        .config("retention.ms", String.valueOf(7L * 24 * 60 * 60 * 1000)) // 7 days
        .build();
  }
}
