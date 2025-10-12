package com.kafka.sample.kafkaconsumerapp;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class KafkaConsumerService {

    private static final Logger LOGGER = LoggerFactory.getLogger(KafkaConsumerService.class);
    private static final String TOPIC = "mon_sujet_securise";
    private static final String GROUP_ID = "my-consumer-group";

    /**
     * Écoute le sujet défini. 
     * Les propriétés du consommateur (group-id, deserializer, SCRAM config) 
     * sont prises depuis application.yml.
     */
    @KafkaListener(topics = TOPIC, groupId = GROUP_ID)
    public void consume(String message) {
        LOGGER.info("!!! Message SÉCURISÉ reçu !!! : '{}'", message);
    }
    
    /**
     * Documentation : 
     * Cette méthode écoute en continu et affiche les messages reçus.
     * Si l'authentification (SCRAM) ou la permission (ACL) échouent, 
     * l'application ne démarrera pas ou génèrera une erreur de connexion/autorisation.
     */
}