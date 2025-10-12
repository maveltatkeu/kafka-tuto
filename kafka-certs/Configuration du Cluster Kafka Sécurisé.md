## Instructions Détaillées : Configuration du Cluster Kafka Sécurisé

C'est la partie infrastructure. Les étapes clés et les configurations nécessaires pour mettre en place ton cluster, à
exécuter sur tes serveurs Kafka.

**Aperçu de la tâche**

1. Configuration de Base de server.properties (Pour un Nœud)
   Pour chaque `nœud` Kafka (par exemple, server.properties pour le `nœud 1`), tu auras besoin de configurer les
   écouteurs pour TLS (port 9093) et d'activer SCRAM.

| Propriété                        | Explication                                           | Valeur (Exemple)                              |
|:---------------------------------|:------------------------------------------------------|-----------------------------------------------|
| `broker.id`                      | Identifiant unique du nœud (1, 2 ou 3)                | 1                                             |
| `listeners`                      | Déclare les protocoles et les ports                   | SSL://:9093                                   |
| `security.inter.broker.protocol` | Protocole utilisé pour la communication inter-brokers | SSL                                           |
| `ssl.client.auth`                | Exige l'authentification du client (pour SCRAM)       | required                                      |
| `ssl.keystore.location`          | Chemin vers le Keystore du broker (certificat)        | 	/path/to/server.keystore.jks                 |
| `ssl.keystore.password`          | Mot de passe du Keystore                              | mot_de_passe_keystore                         |
| `ssl.truststore.location`        | Chemin vers le Truststore (CA public)                 | /path/to/ca.truststore.jks                    |
| `ssl.truststore.password`        | Mot de passe du Truststore                            | mot_de_passe_truststore                       |
| `sasl.enabled.mechanisms`        | Active les mécanismes SASL (SCRAM)                    | SCRAM-SHA-512                                 |
| `authorizer.class.name`          | Active les ACLs                                       | kafka.security.authorizer.SimpleAclAuthorizer | 

**Note d'apprentissage** : Le `Keystore` contient la clé privée et le certificat public du serveur, tandis que le `Truststore` contient les certificats publics (CA) auxquels le serveur fait confiance pour les connexions entrantes.

2. Configuration des Utilisateurs SCRAM (Avec kafka-configs.sh)
   Tu dois créer les utilisateurs et définir leurs mots de passe pour SCRAM, par exemple un utilisateur Producteur et un utilisateur Consommateur. Ces commandes doivent être exécutées sur un des nœuds du cluster.

Ajouter le Producteur SCRAM :

Bash

#### _Crée un utilisateur 'producer_user' avec le mot de passe 'prod-secret'_
`/bin/kafka-configs.sh --bootstrap-server localhost:9093 --command-config /path/to/client-ssl-config.properties --alter --entity-type users --entity-name producer_user --add-config 'SCRAM-SHA-512=[password=prod-secret]'`

Ajouter le Consommateur SCRAM :

Bash

#### _Crée un utilisateur 'consumer_user' avec le mot de passe 'cons-secret'_
`/bin/kafka-configs.sh --bootstrap-server localhost:9093 --command-config /path/to/client-ssl-config.properties --alter --entity-type users --entity-name consumer_user --add-config 'SCRAM-SHA-512=[password=cons-secret]'`

**Note d'apprentissage** : Tu auras besoin d'un fichier de configuration client
(`client-ssl-config.properties`) pour que la commande `kafka-configs.sh` puisse se connecter
au cluster sécurisé avec un utilisateur administrateur (qui a les droits d'écriture
sur la configuration).

3. Configuration des ACLs (Avec kafka-acls.sh)
   Une fois les utilisateurs créés, tu dois leur donner des permissions spécifiques pour lire et écrire sur le sujet que nous allons utiliser, par exemple mon_sujet_securise.

ACL pour le Producteur (producer_user) :

Bash

#### _Donne la permission d'ÉCRIRE sur le sujet 'mon_sujet_securise'_
`/bin/kafka-acls.sh --bootstrap-server localhost:9093 --add --allow-principal User:producer_user --producer --topic mon_sujet_securise --command-config /path/to/client-ssl-config.properties`

ACL pour le Consommateur (consumer_user) :

Bash

#### _Donne la permission de LIRE sur le sujet 'mon_sujet_securise'_
`/bin/kafka-acls.sh --bootstrap-server localhost:9093 --add --allow-principal User:consumer_user --consumer --topic mon_sujet_securise --group my-consumer-group --command-config /path/to/client-ssl-config.properties`
 
