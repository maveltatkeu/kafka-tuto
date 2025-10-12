## Instructions Détaillées : Truststore

Sur une connexion TLS/SSL, les applications Spring Boot (Producteur et Consommateur) ont besoin du Truststore pour vérifier que le broker Kafka auquel elles se connectent est bien celui qu'il prétend être.

**Aperçu de la tâche**

Le Truststore de l'application cliente (`client.truststore.jks`) doit contenir le **certificat public de l'Autorité de Certification (CA)** qui a signé le certificat des brokers Kafka.

Nous allons utiliser l'outil standard de Java, `keytool`, pour générer ce Truststore.

**Outil et Prérequis**
* **Outil** : `keytool` (fourni avec le JDK/JRE de Java).
* **Prérequis** : Tu dois avoir le fichier du certificat public de ton Autorité de Certification (CA) Kafka. Appelons ce fichier `ca-cert.pem`.

### Étape 1 : Génération du Truststore Client

Exécute la commande suivante dans ton terminal. Assure-toi de remplacer les chemins et mots de passe par tes valeurs réelles.

Commande `keytool` :

**Bash**

**_#Commande pour importer le certificat du CA dans un nouveau Truststore_**
`keytool -import -trustcacerts -file /path/to/ca-cert.pem -alias CA_Kafka -keystore client.truststore.jks -storepass mon_mot_de_passe_truststore`

| Paramètre                                | Explication                                                                                                                 |  
|:-----------------------------------------|:----------------------------------------------------------------------------------------------------------------------------| 
| `-import`                                | Indique à keytool d'importer un certificat.                                                                                 | 
| `-trustcacerts`                          | Place le certificat dans la liste des autorités de certification de confiance.                                              |
| `-file /path/to/ca-cert.pem`             | Le chemin vers le certificat public de ton Autorité de Certification Kafka.                                                 |
| `-alias CA_Kafka`                        | Un nom simple pour identifier cette entrée dans le Truststore.                                                              |
| `-keystore client.truststore.jks`        | Le nom du fichier Truststore qui sera créé. C'est le fichier que l'application Spring Boot utilisera.                       | 
| `-storepass mon_mot_de_passe_truststore` | Le mot de passe que tu définis pour protéger le Truststore. C'est le mot de passe que tu utiliseras dans `application.yml`. |
 
###  Documentation Complète (Étapes) :

**1. Récupérer le Certificat CA** : Assure-toi que le fichier `ca-cert.pem` (ou un format similaire comme `.crt`) est accessible sur ta machine de développement ou sur le serveur où l'application sera déployée. C'est le certificat que le cluster Kafka utilise pour signer ses propres certificats.

**2. Exécuter la Commande :** Exécute la commande ci-dessus. `keytool` te demandera de confirmer si tu fais confiance au certificat. Réponds `yes`.

**3. Vérification (Optionnel) :** Tu peux vérifier le contenu du Truststore créé avec cette commande :

Bash

`keytool -list -v -keystore client.truststore.jks`

**4. Implémentation dans Spring Boot :** Une fois le fichier `client.truststore.jks` créé, tu dois le placer à un endroit accessible par tes applications Spring Boot et mettre à jour le fichier `application.yml` :

YAML
```
spring:
  kafka:
    # ... autres configurations ...
    properties:
    # ...
      ssl:
        trust-store-location: file:/path/to/client.truststore.jks # Mettre le chemin EXACT ici
        trust-store-password: mon_mot_de_passe_truststore # Mettre le mot de passe EXACT ici
``` 

