package org.example.kafkaretry.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Student {
  private String id;
  private String name;
  private int age;

  /**
   * number of retries remaining; initialize to 10 at produce-time
   */
  @Builder.Default
  private int retriesLeft = 10;
}
