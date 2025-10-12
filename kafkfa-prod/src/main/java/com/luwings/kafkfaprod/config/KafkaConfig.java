package com.luwings.kafkfaprod.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

  @Bean
  public NewTopic newTopic() {
    return TopicBuilder.name("newTopic")
        .partitions(3)
        .replicas(2)
        .compact()  // or .config("cleanup.policy", "delete")
        .config("retention.ms", "604800000") // 7 days
        .config("segment.bytes", "1073741824") // 1 GB
        .build();
  }
}
