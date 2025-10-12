Creating a secure connection to your **Apache Kafka** cluster is critical for protecting data in transit, ensuring
authentication, and enforcing proper access control. Below is a complete guide on how to secure your Kafka connections
using **SSL/TLS, SASL**, and **ACLs.**

### 1. Overview of Kafka Security Features

Kafka provides multiple layers of security:

| Layer              | Purpose                               | Common Mechanisms                                                |
|:-------------------|:--------------------------------------|:-----------------------------------------------------------------|
| **Encryption**     | Protect data in transit               | SSL/TLS                                                          |
| **Authentication** | Verify client identity                | SASL/PLAIN, SASL/SCRAM, SASL/GSSAPI (Kerberos), SASL/OAUTHBEARER |
| **Authorization**  | Control access to topics & operations | Kafka ACLs                                                       |
| **Auditing**       | Track access & operations             | Broker logs or external tools                                    | 

### 2. Enabling SSL/TLS Encryption

**Step 1: Generate SSL Certificates**

Each broker and client needs a keystore and a truststore.

```angular2html

# Generate a CA
openssl req -new -x509 -keyout ca-key -out ca-cert -days 365

# Generate a key for a broker
keytool -genkey -keystore kafka.broker.keystore.jks -alias broker -keyalg RSA -storepass password -validity 365

# Create a certificate signing request (CSR)
keytool -certreq -keystore kafka.broker.keystore.jks -alias broker -file broker.csr -storepass password

# Sign the CSR with your CA
openssl x509 -req -CA ca-cert -CAkey ca-key -in broker.csr -out broker-signed.crt -days 365 -CAcreateserial -passin pass:password

# Import CA and signed certificate back to keystore
keytool -import -keystore kafka.broker.keystore.jks -alias CARoot -file ca-cert -storepass password
keytool -import -keystore kafka.broker.keystore.jks -alias broker -file broker-signed.crt -storepass password
```
Create truststores similarly for clients and brokers.

**Step 2: Configure Kafka Broker for SSL**

Edit `server.properties` on each broker:

```angular2html
listeners=SSL://:9093
advertised.listeners=SSL://your.broker.hostname:9093

ssl.keystore.location=/path/to/kafka.broker.keystore.jks
ssl.keystore.password=password
ssl.key.password=password
ssl.truststore.location=/path/to/kafka.broker.truststore.jks
ssl.truststore.password=password
ssl.client.auth=required  # enforce client authentication
security.inter.broker.protocol=SSL
```
Restart the broker after changes.

**Step 3: Configure Client for SSL**

Add SSL settings to `producer.properties` or `consumer.properties`:

```angular2html
security.protocol=SSL
ssl.truststore.location=/path/to/client.truststore.jks
ssl.truststore.password=password
ssl.keystore.location=/path/to/client.keystore.jks
ssl.keystore.password=password
ssl.key.password=password
```

### 3. Enabling Authentication (SASL) 

You can add **SASL** for stronger authentication (in addition to SSL encryption).

Example: **SASL/SCRAM**

**Broker configuration (`server.properties`):**

```angular2html
listeners=SASL_SSL://:9094
advertised.listeners=SASL_SSL://your.broker.hostname:9094
security.inter.broker.protocol=SASL_SSL
sasl.mechanism.inter.broker.protocol=SCRAM-SHA-512
sasl.enabled.mechanisms=SCRAM-SHA-512
```
**Client configuration:**

```angular2html
security.protocol=SASL_SSL
sasl.mechanism=SCRAM-SHA-512
sasl.jaas.config=org.apache.kafka.common.security.scram.ScramLoginModule required \
  username="clientuser" \
  password="clientpassword";
```
**Add user credentials to Kafka:**

```angular2html
kafka-configs.sh --alter --add-config 'SCRAM-SHA-512=[password=clientpassword]' \
  --entity-type users --entity-name clientuser --bootstrap-server localhost:9092
```

### 4. Setting Up Kafka ACLs (Authorization)

Enable authorization in `server.properties`:
```angular2html
authorizer.class.name=kafka.security.authorizer.AclAuthorizer
super.users=User:admin
```
Then grant access:
```angular2html
kafka-acls.sh --authorizer-properties zookeeper.connect=localhost:2181 \
  --add --allow-principal User:clientuser --operation Read --topic my-topic

kafka-acls.sh --authorizer-properties zookeeper.connect=localhost:2181 \
  --add --allow-principal User:clientuser --operation Write --topic my-topic
```
### 5. Client Connection Test
Once everything is configured, test connectivity:
```angular2html
kafka-console-producer.sh \
  --broker-list your.broker.hostname:9093 \
  --topic secure-topic \
  --producer.config client-ssl.properties
```
and
```angular2html
kafka-console-consumer.sh \
  --bootstrap-server your.broker.hostname:9093 \
  --topic secure-topic \
  --from-beginning \
  --consumer.config client-ssl.properties
```
### 6. Best Practices
* Always use **SASL_SSL** for both encryption and authentication.
* Rotate SSL certificates regularly.
* Use **SCRAM-SHA-512** over **PLAIN** for better password security.
* Enforce ACLs on all topics and groups.
* Avoid storing credentials in plain text—use a secure secrets manager (e.g., HashiCorp Vault, AWS Secrets Manager).
* Enable **audit logging** for access monitoring.

# Instructions Détaillées : Configuration du Cluster Kafka Sécurisé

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

**Note d'apprentissage** : Le `Keystore` contient la clé privée et le certificat public du serveur, tandis que le
`Truststore` contient les certificats publics (CA) auxquels le serveur fait confiance pour les connexions entrantes.

2. Configuration des Utilisateurs SCRAM (Avec kafka-configs.sh)
   Tu dois créer les utilisateurs et définir leurs mots de passe pour SCRAM, par exemple un utilisateur Producteur et un
   utilisateur Consommateur. Ces commandes doivent être exécutées sur un des nœuds du cluster.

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
   Une fois les utilisateurs créés, tu dois leur donner des permissions spécifiques pour lire et écrire sur le sujet que
   nous allons utiliser, par exemple mon_sujet_securise.

ACL pour le Producteur (producer_user) :

Bash

#### _Donne la permission d'ÉCRIRE sur le sujet 'mon_sujet_securise'_

`/bin/kafka-acls.sh --bootstrap-server localhost:9093 --add --allow-principal User:producer_user --producer --topic mon_sujet_securise --command-config /path/to/client-ssl-config.properties`

ACL pour le Consommateur (consumer_user) :

Bash

#### _Donne la permission de LIRE sur le sujet 'mon_sujet_securise'_

`/bin/kafka-acls.sh --bootstrap-server localhost:9093 --add --allow-principal User:consumer_user --consumer --topic mon_sujet_securise --group my-consumer-group --command-config /path/to/client-ssl-config.properties`
 
