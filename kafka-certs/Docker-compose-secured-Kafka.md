## 🐳 Secure Kafka with SSL + SASL/SCRAM (Docker Compose Example)

Below is a minimal but complete configuration you can paste into a file called:

> docker-compose.yml

```angular2html
version: '3.8'

services:
zookeeper:
image: confluentinc/cp-zookeeper:7.6.0
container_name: zookeeper
environment:
ZOOKEEPER_CLIENT_PORT: 2181
ZOOKEEPER_TICK_TIME: 2000

kafka:
image: confluentinc/cp-kafka:7.6.0
container_name: kafka
depends_on:
- zookeeper
ports:
- "9092:9092"   # SASL_SSL listener
environment:
KAFKA_BROKER_ID: 1
KAFKA_ZOOKEEPER_CONNECT: "zookeeper:2181"

# ----------------------
# Security configuration
# ----------------------
KAFKA_LISTENERS: SASL_SSL://0.0.0.0:9092
KAFKA_ADVERTISED_LISTENERS: SASL_SSL://localhost:9092
KAFKA_SECURITY_INTER_BROKER_PROTOCOL: SASL_SSL
KAFKA_SASL_ENABLED_MECHANISMS: SCRAM-SHA-512
KAFKA_SASL_MECHANISM_INTER_BROKER_PROTOCOL: SCRAM-SHA-512

# Create SCRAM users
KAFKA_OPTS: "-Djava.security.auth.login.config=/etc/kafka/server_jaas.conf"

KAFKA_SSL_KEYSTORE_FILENAME: kafka.broker.keystore.jks
KAFKA_SSL_KEYSTORE_CREDENTIALS: broker_creds
KAFKA_SSL_KEY_CREDENTIALS: broker_key_creds
KAFKA_SSL_TRUSTSTORE_FILENAME: kafka.broker.truststore.jks
KAFKA_SSL_TRUSTSTORE_CREDENTIALS: broker_trust_creds
KAFKA_SSL_CLIENT_AUTH: required

# ACL authorizer
KAFKA_AUTHORIZER_CLASS_NAME: kafka.security.authorizer.AclAuthorizer
KAFKA_ALLOW_EVERYONE_IF_NO_ACL_FOUND: false
KAFKA_SUPER_USERS: User:admin

volumes:
- ./secrets:/etc/kafka/secrets
- ./config/server_jaas.conf:/etc/kafka/server_jaas.conf

kafka-client:
image: confluentinc/cp-kafka:7.6.0
container_name: kafka-client
depends_on:
- kafka
volumes:
- ./secrets:/etc/kafka/secrets
- ./config/client.properties:/etc/kafka/client.properties
entrypoint: /bin/bash
tty: true
```

## 🗝️ File Structure

You’ll need the following folder structure:

```angular2html
.
├── docker-compose.yml
├── config/
│   ├── server_jaas.conf
│   └── client.properties
└── secrets/
├── kafka.broker.keystore.jks
├── kafka.broker.truststore.jks
├── broker_creds
├── broker_key_creds
├── broker_trust_creds
```

### 1. Create JAAS Config for SASL/SCRAM

> config/server_jaas.conf

```yaml
KafkaServer {
org.apache.kafka.common.security.scram.ScramLoginModule required
username="admin"
password="admin-secret";
};
```

> config/client.properties

```angular2html
security.protocol=SASL_SSL
sasl.mechanism=SCRAM-SHA-512
ssl.truststore.location=/etc/kafka/secrets/kafka.broker.truststore.jks
ssl.truststore.password=password
ssl.keystore.location=/etc/kafka/secrets/kafka.broker.keystore.jks
ssl.keystore.password=password
ssl.key.password=password
sasl.jaas.config=org.apache.kafka.common.security.scram.ScramLoginModule required \
username="admin" \
password="admin-secret";
```

### 2. Generate SSL Certificates

You can reuse the commands from before, but here’s a quick version:

```angular2html
mkdir -p secrets

# Generate CA
openssl req -new -x509 -keyout secrets/ca-key -out secrets/ca-cert -days 365 -passout pass:password -subj "/CN=ca.kafka"

# Generate broker keystore
keytool -genkey -keystore secrets/kafka.broker.keystore.jks -alias broker -keyalg RSA \
-storepass password -keypass password -dname "CN=broker"

keytool -certreq -keystore secrets/kafka.broker.keystore.jks -alias broker -file secrets/broker.csr -storepass password

openssl x509 -req -CA secrets/ca-cert -CAkey secrets/ca-key -in secrets/broker.csr \
-out secrets/broker-signed.crt -days 365 -CAcreateserial -passin pass:password

keytool -import -keystore secrets/kafka.broker.keystore.jks -alias CARoot -file secrets/ca-cert -storepass password -noprompt
keytool -import -keystore secrets/kafka.broker.keystore.jks -alias broker -file secrets/broker-signed.crt -storepass password -noprompt

# Create truststore
keytool -import -keystore secrets/kafka.broker.truststore.jks -alias CARoot -file secrets/ca-cert -storepass password -noprompt
```

### 🔄 3. Start the Cluster

`docker compose up -d`

Kafka will start with SASL_SSL, using the credentials and certificates provided.

### 🧪 4. Test a Secure Connection

Once the containers are up:

`docker exec -it kafka-client bash`

Inside the container:

```angular2html
# Create a topic
kafka-topics --create --topic secure-topic --bootstrap-server kafka:9092 \
--command-config /etc/kafka/client.properties --replication-factor 1 --partitions 1

# Produce a message
kafka-console-producer --topic secure-topic --broker-list kafka:9092 \
--producer.config /etc/kafka/client.properties
```

Then in another terminal:

```angular2html
docker exec -it kafka-client bash
kafka-console-consumer --topic secure-topic --bootstrap-server kafka:9092 \
--consumer.config /etc/kafka/client.properties --from-beginning
```

You should see messages securely transmitted using **SASL_SSL**.

### ✅ Summary

This setup provides:

| Feature                  | Enabled | Description                                 |
|--------------------------|---------|---------------------------------------------|
| **SSL/TLS**              | ✅       | Encrypts traffic between clients & brokers  |
| **SASL/SCRAM-SHA-512**   | ✅       | Secure client authentication                |
| **Authorization (ACLs)** | ⚙️      | Can be enabled for per-topic access control |
| **Local Certificates**   | ✅       | Self-signed CA for testing                  |

Below, you’ll add and manage Kafka ACLs (Access Control Lists) so you can precisely control who can produce or consume.
messages from your secure Kafka cluster.

## 🧱 Extending the Secure Kafka Setup with ACLs

ACLs (Access Control Lists) define **which users** (SASL principals) can perform **which operations** (Read, Write, etc.) on **which resources** (topics, groups, etc.).

**🧩 1. Confirm Authorization Is Enabled**

Make sure this line is present in your Kafka broker’s environment (in `docker-compose.yml`):
```angular2html
KAFKA_AUTHORIZER_CLASS_NAME: kafka.security.authorizer.AclAuthorizer
KAFKA_ALLOW_EVERYONE_IF_NO_ACL_FOUND: false
KAFKA_SUPER_USERS: User:admin
```
That means:
* ACL enforcement is **active**
* Only the admin user has unrestricted access (superuser)

**👤 2. Create Additional SASL Users**

You can add more SASL/SCRAM users with:
```angular2html
docker exec -it kafka bash
```
Inside the container:
```angular2html
kafka-configs --alter \
  --bootstrap-server kafka:9092 \
  --entity-type users \
  --entity-name producer1 \
  --add-config 'SCRAM-SHA-512=[password=prodpass]'

kafka-configs --alter \
  --bootstrap-server kafka:9092 \
  --entity-type users \
  --entity-name consumer1 \
  --add-config 'SCRAM-SHA-512=[password=conspass]'
```
**⚙️ 3. Create Client Config Files for Each User**

In your host folder `config/`, create two new property files.
> config/producer1.properties
```angular2html
security.protocol=SASL_SSL
sasl.mechanism=SCRAM-SHA-512
ssl.truststore.location=/etc/kafka/secrets/kafka.broker.truststore.jks
ssl.truststore.password=password
ssl.keystore.location=/etc/kafka/secrets/kafka.broker.keystore.jks
ssl.keystore.password=password
ssl.key.password=password
sasl.jaas.config=org.apache.kafka.common.security.scram.ScramLoginModule required \
  username="producer1" \
  password="prodpass";
```
> config/consumer1.properties
```angular2html
security.protocol=SASL_SSL
sasl.mechanism=SCRAM-SHA-512
ssl.truststore.location=/etc/kafka/secrets/kafka.broker.truststore.jks
ssl.truststore.password=password
ssl.keystore.location=/etc/kafka/secrets/kafka.broker.keystore.jks
ssl.keystore.password=password
ssl.key.password=password
sasl.jaas.config=org.apache.kafka.common.security.scram.ScramLoginModule required \
  username="consumer1" \
  password="conspass";
```
**🔒 4. Grant ACL Permissions**

Now, still inside the **Kafka container**, let’s create a topic and assign access controls.
```angular2html
# Create a secure topic
kafka-topics --create \
  --bootstrap-server kafka:9092 \
  --topic secure-topic \
  --command-config /etc/kafka/client.properties \
  --replication-factor 1 --partitions 1
```
Now grant `producer1` permission to write to it:
```angular2html
kafka-acls --bootstrap-server kafka:9092 \
  --add --allow-principal User:producer1 \
  --operation Write --topic secure-topic \
  --command-config /etc/kafka/client.properties
```
Grant `consumer1` permission to read it:
```angular2html
kafka-acls --bootstrap-server kafka:9092 \
  --add --allow-principal User:consumer1 \
  --operation Read --topic secure-topic \
  --group consumer-group-1 \
  --command-config /etc/kafka/client.properties
```
**🔍 5. Verify ACLs**

List ACLs for your topic:
```angular2html
kafka-acls --bootstrap-server kafka:9092 \
  --list \
  --topic secure-topic \
  --command-config /etc/kafka/client.properties
```
You should see something like:
```angular2html
Current ACLs for resource `Topic:LITERAL:secure-topic`:
  User:producer1 has Allow permission for operations: Write from hosts: *
  User:consumer1 has Allow permission for operations: Read from hosts: *
```
**🧪 6. Test ACL Enforcement**

Inside kafka-client container:

**Test producer1:**

```angular2html
kafka-console-producer \
  --broker-list kafka:9092 \
  --topic secure-topic \
  --producer.config /etc/kafka/producer1.properties
```
✅ You should be able to produce messages.

**Test consumer1:**
```angular2html
kafka-console-consumer \
  --bootstrap-server kafka:9092 \
  --topic secure-topic \
  --from-beginning \
  --group consumer-group-1 \
  --consumer.config /etc/kafka/consumer1.properties
```
✅ You should see the messages produced earlier.

Try unauthorized access

If `producer1` tries to consume or `consumer1` tries to produce, you’ll see an error like:
```angular2html
org.apache.kafka.common.errors.TopicAuthorizationException: Not authorized to access topics: [secure-topic]
```
| Component              | Purpose                     | Example                      |
| ---------------------- | --------------------------- | ---------------------------- |
| **SSL/TLS**            | Encrypt communication       | `security.protocol=SASL_SSL` |
| **SASL/SCRAM-SHA-512** | Authenticate users          | `sasl.jaas.config=...`       |
| **ACLs**               | Enforce access control      | `kafka-acls --add ...`       |
| **Admin user**         | Superuser with full control | `super.users=User:admin`     |
| **Separate users**     | Producer & Consumer         | Fine-grained ACLs            |

**💡 Optional Enhancements**
* 🔁 Use Kafka REST Proxy or Kafka Connect with the same SASL_SSL settings.
* 🔒 Use a secrets manager (e.g., HashiCorp Vault, AWS Secrets Manager) to store passwords.
* 📜 Enable audit logging for compliance visibility.

# 🧩 Secure Kafka + Schema Registry (SSL + SASL/SCRAM)

Complete secure Kafka stack by adding a **Schema Registry** configured to use the same **SSL + SASL/SCRAM** authentication you’ve already set up.

We’ll extend your previous docker-compose.yml by adding a **Schema Registry** container that connects securely to Kafka using SASL_SSL.

**🐳 Updated docker-compose.yml**

Add this new service under your existing ones:
```angular2html
  schema-registry:
    image: confluentinc/cp-schema-registry:7.6.0
    container_name: schema-registry
    depends_on:
      - kafka
    ports:
      - "8081:8081"
    environment:
      SCHEMA_REGISTRY_HOST_NAME: schema-registry
      SCHEMA_REGISTRY_LISTENERS: https://0.0.0.0:8081

      # Secure connection to Kafka
      SCHEMA_REGISTRY_KAFKASTORE_BOOTSTRAP_SERVERS: SASL_SSL://kafka:9092

      # Match Kafka security settings
      SCHEMA_REGISTRY_KAFKASTORE_SECURITY_PROTOCOL: SASL_SSL
      SCHEMA_REGISTRY_KAFKASTORE_SASL_MECHANISM: SCRAM-SHA-512
      SCHEMA_REGISTRY_KAFKASTORE_SSL_TRUSTSTORE_LOCATION: /etc/kafka/secrets/kafka.broker.truststore.jks
      SCHEMA_REGISTRY_KAFKASTORE_SSL_TRUSTSTORE_PASSWORD: password
      SCHEMA_REGISTRY_KAFKASTORE_SSL_KEYSTORE_LOCATION: /etc/kafka/secrets/kafka.broker.keystore.jks
      SCHEMA_REGISTRY_KAFKASTORE_SSL_KEYSTORE_PASSWORD: password
      SCHEMA_REGISTRY_KAFKASTORE_SSL_KEY_PASSWORD: password

      # SASL credentials (same admin user)
      SCHEMA_REGISTRY_KAFKASTORE_SASL_JAAS_CONFIG: >
        org.apache.kafka.common.security.scram.ScramLoginModule required
        username="admin"
        password="admin-secret";

      # Enable HTTPS on the Schema Registry
      SCHEMA_REGISTRY_SSL_KEYSTORE_LOCATION: /etc/kafka/secrets/kafka.broker.keystore.jks
      SCHEMA_REGISTRY_SSL_KEYSTORE_PASSWORD: password
      SCHEMA_REGISTRY_SSL_KEY_PASSWORD: password
      SCHEMA_REGISTRY_SSL_TRUSTSTORE_LOCATION: /etc/kafka/secrets/kafka.broker.truststore.jks
      SCHEMA_REGISTRY_SSL_TRUSTSTORE_PASSWORD: password
      SCHEMA_REGISTRY_SSL_CLIENT_AUTH: true

    volumes:
      - ./secrets:/etc/kafka/secrets
```
**⚙️ Folder Structure Recap**

Your folder tree should now look like this:

```angular2html
.
├── docker-compose.yml
├── config/
│   ├── server_jaas.conf
│   ├── client.properties
│   ├── producer1.properties
│   └── consumer1.properties
└── secrets/
    ├── kafka.broker.keystore.jks
    ├── kafka.broker.truststore.jks
    ├── broker_creds
    ├── broker_key_creds
    ├── broker_trust_creds
    ├── ca-cert
    ├── ca-key
    ├── broker-signed.crt
    └── broker.csr
```
**🔄 Start the Secure Cluster with Schema Registry**

`docker compose up -d`

After everything is running, check:

`docker ps`

You should see containers for:
* zookeeper
* kafka
* schema-registry
* kafka-client

## 🔍 Verify Secure Schema Registry Connectivity 
### 1. Check that Schema Registry is listening on HTTPS:
`curl -k https://localhost:8081/subjects`

If it’s empty, you’ll get:

`[]`

✅ This confirms it’s serving requests securely over HTTPS.

### 2. Register a schema securely

From the kafka-client container:

`docker exec -it kafka-client bash`

Then, inside the container:

```shell
curl -k -X POST https://schema-registry:8081/subjects/secure-topic-value/versions \
  -H "Content-Type: application/vnd.schemaregistry.v1+json" \
  -d '{"schema": "{\"type\":\"record\",\"name\":\"User\",\"fields\":[{\"name\":\"name\",\"type\":\"string\"},{\"name\":\"age\",\"type\":\"int\"}]}"}'
```
```json
{"id":1}
```
✅ You’ve securely registered your first Avro schema!
### 3. List registered schemas
`curl -k https://schema-registry:8081/subjects`

Output:
```json
["secure-topic-value"]
```
### 🧠 4. Secure Access Control (Optional)
By default, the Schema Registry connects to Kafka as the admin user.
You can create a dedicated user (e.g. `schemauser`) and restrict its access via ACLs:
```
kafka-configs --alter --bootstrap-server kafka:9092 \
  --entity-type users --entity-name schemauser \
  --add-config 'SCRAM-SHA-512=[password=schemapass]'
```
Then grant the necessary ACLs:
```shell
kafka-acls --bootstrap-server kafka:9092 \
  --add --allow-principal User:schemauser \
  --operation Write --topic _schemas \
  --command-config /etc/kafka/client.properties

kafka-acls --bootstrap-server kafka:9092 \
  --add --allow-principal User:schemauser \
  --operation Read --topic _schemas \
  --command-config /etc/kafka/client.properties
```
Then update your Schema Registry’s environment variables:
```shell
SCHEMA_REGISTRY_KAFKASTORE_SASL_JAAS_CONFIG: >
  org.apache.kafka.common.security.scram.ScramLoginModule required
  username="schemauser"
  password="schemapass";
```

Restart the Schema Registry after changing credentials.

| Component           | Secure Feature            | Protocol    |
| ------------------- | ------------------------- | ----------- |
| **Kafka**           | SASL/SCRAM + SSL          | `SASL_SSL`  |
| **Schema Registry** | HTTPS + SASL_SSL to Kafka | `SASL_SSL`  |
| **Zookeeper**       | Internal only             | Not exposed |
| **Client Tools**    | Authenticated with SCRAM  | `SASL_SSL`  |

This setup ensures end-to-end encryption and authentication between:
* Kafka brokers
* Schema Registry
* Producers/Consumers
* Admin clients

#### Now we’ll complete your secure Kafka ecosystem by adding Kafka Connect, fully integrated with SSL + SASL/SCRAM security and the Schema Registry (also secure), and we’ll connect it to a PostgreSQL database to demonstrate a secure data ingestion pipeline.

### 🧱 Final Architecture Overview

Here’s what your final secure stack will include:
```scss
PostgreSQL → Kafka Connect → Kafka (SASL_SSL) → Schema Registry (HTTPS)
```
* ✅ Fully encrypted (SSL/TLS)
* ✅ Authenticated (SASL/SCRAM)
* ✅ Schema-aware ingestion using Avro via Schema Registry

### 🐳 Full `docker-compose.yml`
Below is the extended configuration — add Kafka Connect and PostgreSQL to your existing stack:
```yaml
version: '3.8'

services:
  zookeeper:
    image: confluentinc/cp-zookeeper:7.6.0
    container_name: zookeeper
    environment:
      ZOOKEEPER_CLIENT_PORT: 2181
      ZOOKEEPER_TICK_TIME: 2000

  kafka:
    image: confluentinc/cp-kafka:7.6.0
    container_name: kafka
    depends_on:
      - zookeeper
    ports:
      - "9092:9092"
    environment:
      KAFKA_BROKER_ID: 1
      KAFKA_ZOOKEEPER_CONNECT: zookeeper:2181

      KAFKA_LISTENERS: SASL_SSL://0.0.0.0:9092
      KAFKA_ADVERTISED_LISTENERS: SASL_SSL://kafka:9092
      KAFKA_SECURITY_INTER_BROKER_PROTOCOL: SASL_SSL
      KAFKA_SASL_ENABLED_MECHANISMS: SCRAM-SHA-512
      KAFKA_SASL_MECHANISM_INTER_BROKER_PROTOCOL: SCRAM-SHA-512

      KAFKA_OPTS: "-Djava.security.auth.login.config=/etc/kafka/server_jaas.conf"

      KAFKA_SSL_KEYSTORE_FILENAME: kafka.broker.keystore.jks
      KAFKA_SSL_KEYSTORE_CREDENTIALS: broker_creds
      KAFKA_SSL_KEY_CREDENTIALS: broker_key_creds
      KAFKA_SSL_TRUSTSTORE_FILENAME: kafka.broker.truststore.jks
      KAFKA_SSL_TRUSTSTORE_CREDENTIALS: broker_trust_creds
      KAFKA_SSL_CLIENT_AUTH: required

      KAFKA_AUTHORIZER_CLASS_NAME: kafka.security.authorizer.AclAuthorizer
      KAFKA_ALLOW_EVERYONE_IF_NO_ACL_FOUND: false
      KAFKA_SUPER_USERS: User:admin

    volumes:
      - ./secrets:/etc/kafka/secrets
      - ./config/server_jaas.conf:/etc/kafka/server_jaas.conf

  schema-registry:
    image: confluentinc/cp-schema-registry:7.6.0
    container_name: schema-registry
    depends_on:
      - kafka
    ports:
      - "8081:8081"
    environment:
      SCHEMA_REGISTRY_HOST_NAME: schema-registry
      SCHEMA_REGISTRY_LISTENERS: https://0.0.0.0:8081
      SCHEMA_REGISTRY_KAFKASTORE_BOOTSTRAP_SERVERS: SASL_SSL://kafka:9092
      SCHEMA_REGISTRY_KAFKASTORE_SECURITY_PROTOCOL: SASL_SSL
      SCHEMA_REGISTRY_KAFKASTORE_SASL_MECHANISM: SCRAM-SHA-512
      SCHEMA_REGISTRY_KAFKASTORE_SSL_TRUSTSTORE_LOCATION: /etc/kafka/secrets/kafka.broker.truststore.jks
      SCHEMA_REGISTRY_KAFKASTORE_SSL_TRUSTSTORE_PASSWORD: password
      SCHEMA_REGISTRY_KAFKASTORE_SSL_KEYSTORE_LOCATION: /etc/kafka/secrets/kafka.broker.keystore.jks
      SCHEMA_REGISTRY_KAFKASTORE_SSL_KEYSTORE_PASSWORD: password
      SCHEMA_REGISTRY_KAFKASTORE_SSL_KEY_PASSWORD: password
      SCHEMA_REGISTRY_KAFKASTORE_SASL_JAAS_CONFIG: >
        org.apache.kafka.common.security.scram.ScramLoginModule required
        username="admin"
        password="admin-secret";
      SCHEMA_REGISTRY_SSL_KEYSTORE_LOCATION: /etc/kafka/secrets/kafka.broker.keystore.jks
      SCHEMA_REGISTRY_SSL_KEYSTORE_PASSWORD: password
      SCHEMA_REGISTRY_SSL_KEY_PASSWORD: password
      SCHEMA_REGISTRY_SSL_TRUSTSTORE_LOCATION: /etc/kafka/secrets/kafka.broker.truststore.jks
      SCHEMA_REGISTRY_SSL_TRUSTSTORE_PASSWORD: password
      SCHEMA_REGISTRY_SSL_CLIENT_AUTH: true
    volumes:
      - ./secrets:/etc/kafka/secrets

  postgres:
    image: postgres:15
    container_name: postgres
    environment:
      POSTGRES_USER: connectuser
      POSTGRES_PASSWORD: connectpass
      POSTGRES_DB: demo
    ports:
      - "5432:5432"
    volumes:
      - ./initdb:/docker-entrypoint-initdb.d

  connect:
    image: confluentinc/cp-kafka-connect:7.6.0
    container_name: kafka-connect
    depends_on:
      - kafka
      - schema-registry
      - postgres
    ports:
      - "8083:8083"
    environment:
      CONNECT_BOOTSTRAP_SERVERS: SASL_SSL://kafka:9092
      CONNECT_REST_PORT: 8083
      CONNECT_REST_ADVERTISED_HOST_NAME: connect
      CONNECT_GROUP_ID: "connect-cluster"
      CONNECT_CONFIG_STORAGE_TOPIC: _connect-configs
      CONNECT_OFFSET_STORAGE_TOPIC: _connect-offsets
      CONNECT_STATUS_STORAGE_TOPIC: _connect-status
      CONNECT_KEY_CONVERTER: org.apache.kafka.connect.storage.StringConverter
      CONNECT_VALUE_CONVERTER: io.confluent.connect.avro.AvroConverter
      CONNECT_VALUE_CONVERTER_SCHEMA_REGISTRY_URL: https://schema-registry:8081
      CONNECT_VALUE_CONVERTER_BASIC_AUTH_CREDENTIALS_SOURCE: USER_INFO
      CONNECT_VALUE_CONVERTER_BASIC_AUTH_USER_INFO: admin:admin-secret

      # Secure Schema Registry connection
      CONNECT_SCHEMA_REGISTRY_URL: https://schema-registry:8081
      CONNECT_SCHEMA_REGISTRY_SSL_TRUSTSTORE_LOCATION: /etc/kafka/secrets/kafka.broker.truststore.jks
      CONNECT_SCHEMA_REGISTRY_SSL_TRUSTSTORE_PASSWORD: password
      CONNECT_SCHEMA_REGISTRY_SSL_KEYSTORE_LOCATION: /etc/kafka/secrets/kafka.broker.keystore.jks
      CONNECT_SCHEMA_REGISTRY_SSL_KEYSTORE_PASSWORD: password
      CONNECT_SCHEMA_REGISTRY_SSL_KEY_PASSWORD: password

      # Secure Kafka connection
      CONNECT_SECURITY_PROTOCOL: SASL_SSL
      CONNECT_SASL_MECHANISM: SCRAM-SHA-512
      CONNECT_SASL_JAAS_CONFIG: org.apache.kafka.common.security.scram.ScramLoginModule required \
        username="admin" \
        password="admin-secret";

      # SSL truststore for Connect
      CONNECT_SSL_TRUSTSTORE_LOCATION: /etc/kafka/secrets/kafka.broker.truststore.jks
      CONNECT_SSL_TRUSTSTORE_PASSWORD: password
      CONNECT_SSL_KEYSTORE_LOCATION: /etc/kafka/secrets/kafka.broker.keystore.jks
      CONNECT_SSL_KEYSTORE_PASSWORD: password
      CONNECT_SSL_KEY_PASSWORD: password

      # Internal topics replication
      CONNECT_CONFIG_STORAGE_REPLICATION_FACTOR: 1
      CONNECT_OFFSET_STORAGE_REPLICATION_FACTOR: 1
      CONNECT_STATUS_STORAGE_REPLICATION_FACTOR: 1

      # Plugin path
      CONNECT_PLUGIN_PATH: /usr/share/java,/etc/kafka-connect/jars

    volumes:
      - ./secrets:/etc/kafka/secrets
      - ./connect-plugins:/etc/kafka-connect/jars
```
### 🧾 Folder Structure Recap
```angular2html
.
├── docker-compose.yml
├── config/
│   ├── server_jaas.conf
│   ├── client.properties
│   ├── producer1.properties
│   └── consumer1.properties
├── secrets/              # SSL keys & truststores
│   ├── kafka.broker.keystore.jks
│   ├── kafka.broker.truststore.jks
│   └── ...
├── connect-plugins/      # JDBC connector JARs
│   ├── kafka-connect-jdbc-*.jar
│   └── postgresql-*.jar
└── initdb/               # SQL to create demo table
    └── init.sql
```
### 🧩 1. Download Kafka Connect JDBC + PostgreSQL Drivers
Place the following JARs into `./connect-plugins/`: 

* [Confluent Kafka Connect JDBC](https://www.confluent.io/hub/confluentinc/kafka-connect-jdbc)
* [PostgreSQL JDBC driver](https://jdbc.postgresql.org/download/)

For example:
```
connect-plugins/
├── kafka-connect-jdbc-10.7.4.jar
└── postgresql-42.7.3.jar
```
### 🧩 2. Initialize PostgreSQL Database
>initdb/init.sql
```sql
CREATE TABLE users (
    id SERIAL PRIMARY KEY,
    name VARCHAR(50),
    email VARCHAR(100),
    created_at TIMESTAMP DEFAULT NOW()
);

INSERT INTO users (name, email) VALUES
('Alice', 'alice@example.com'),
('Bob', 'bob@example.com');
```
### 🔄 3. Start Everything

`docker compose up -d`

### 🔌 4. Create a Secure JDBC Source Connector

Run this from your host (or inside the `connect` container):
```shell
curl -k -X POST https://localhost:8083/connectors \
  -H "Content-Type: application/json" \
  -d '{
    "name": "jdbc-postgres-source",
    "config": {
      "connector.class": "io.confluent.connect.jdbc.JdbcSourceConnector",
      "connection.url": "jdbc:postgresql://postgres:5432/demo?user=connectuser&password=connectpass",
      "mode": "incrementing",
      "incrementing.column.name": "id",
      "topic.prefix": "postgres-",
      "poll.interval.ms": 10000,
      "tasks.max": 1,
      "key.converter": "org.apache.kafka.connect.storage.StringConverter",
      "value.converter": "io.confluent.connect.avro.AvroConverter",
      "value.converter.schema.registry.url": "https://schema-registry:8081",
      "value.converter.basic.auth.credentials.source": "USER_INFO",
      "value.converter.basic.auth.user.info": "admin:admin-secret"
    }
  }'
```
### 🔍 5. Verify Connector and Data Flow
List active connectors:
```shell
curl -k https://localhost:8083/connectors
```
You should see:
```json
["jdbc-postgres-source"]
```
Now check messages from Kafka:
```shell
docker exec -it kafka-client bash
kafka-console-consumer \
  --bootstrap-server kafka:9092 \
  --topic postgres-users \
  --from-beginning \
  --consumer.config /etc/kafka/client.properties
```
You’ll see Avro records representing your users table data 🎉

###  ✅ Security Summary

| Component       | Protocol         | Auth          | Description          |
| --------------- | ---------------- | ------------- | -------------------- |
| Kafka           | SASL_SSL         | SCRAM-SHA-512 | Core message broker  |
| Schema Registry | HTTPS + SASL_SSL | SCRAM-SHA-512 | Manages Avro schemas |
| Kafka Connect   | SASL_SSL + HTTPS | SCRAM-SHA-512 | Secure ingestion     |
| PostgreSQL      | Local            | Password auth | Data source          |











