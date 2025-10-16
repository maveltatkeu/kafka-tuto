package com.kafka.sample.kafkaproducerapp;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.LocalDateTime;

@Service
public class KafkaProducerService {

  private static final Logger LOGGER = LoggerFactory.getLogger(KafkaProducerService.class);
  private static final String TOPIC = "mon_sujet_securise";

  // Un template fourni par Spring pour envoyer des messages Kafka
  @Autowired
  private KafkaTemplate<String, String> kafkaTemplate;

  /**
   * Tâche planifiée qui envoie un message toutes les 5 secondes.
   * Cette méthode démontre l'utilisation du template.
   */
  @Scheduled(fixedRate = 5000)
  public void sendMessage() {
    String message = "Message sécurisé envoyé à: " + LocalDateTime.now();

    // La méthode send() retourne un objet ListenableFuture que nous pouvons utiliser
    // pour ajouter des callbacks de succès ou d'échec.
    kafkaTemplate.send(TOPIC, message)
        .whenComplete((result, ex) -> {
          if (ex == null) {
            LOGGER.info("Message envoyé avec succès: '{}' vers la partition {} et l'offset {}",
                message, result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
          } else {
            LOGGER.error("Échec de l'envoi du message: {}", message, ex);
          }
        });
  }

  /**
   * Documentation : Méthode manuelle pour l'envoi (si non planifié).
   */
  public void sendManualMessage(String key, String data) {
    kafkaTemplate.send(TOPIC, key, data);
  }
}