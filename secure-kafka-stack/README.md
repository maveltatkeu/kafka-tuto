Secure Kafka Stack - Ready-to-run zip
====================================

Contents:
- docker-compose.yml
- config/server_jaas.conf
- initdb/init.sql
- connectors/jdbc-postgres-source.json
- scripts/generate_certs.sh  -> generate JKS keystore & truststore in ./secrets (requires openssl & keytool)
- scripts/kafka-scram-setup.sh -> create SCRAM users & ACLs inside kafka container
- connect-plugins/ (place JDBC connector and Postgres driver JARs here)
- student-producer/ (Spring Boot producer project)
- student-consumer/ (Spring Boot consumer project)

Defaults (embedded in configs):
- Keystore/truststore password: password
- Kafka admin user: admin / admin-secret
- App user: appuser / apppass
- Connect DB user: connectuser / connectpass
- CN used for broker certificate: kafka

Quick start:
1. Install prerequisites: docker & docker-compose, keytool (Java), openssl, Maven (for building apps).
2. From the project root, generate certificates:
   ./scripts/generate_certs.sh
   (this writes files into ./secrets/*)
3. Start the stack:
   docker compose up -d
4. Create SCRAM users & ACLs:
   ./scripts/kafka-scram-setup.sh
5. Place JDBC connector JAR and Postgres JDBC driver into ./connect-plugins/
6. Register the JDBC source connector (example):
   curl -k -X POST -H "Content-Type: application/json" --data @connectors/jdbc-postgres-source.json https://localhost:8083/connectors
7. Build & run Spring Boot apps inside Docker (see student-producer/ and student-consumer/ README files inside).

If you want, I can also provide a small wrapper script that builds the Spring apps into Docker images and brings them up automatically.
 
### What’s inside (high level)

* docker-compose.yml — full secure stack (Zookeeper, Kafka SASL_SSL SCRAM, Schema Registry HTTPS, Kafka Connect, Postgres).
* scripts/generate_certs.sh — generates CA, broker cert, creates JKS keystore & truststore (you must run this locally; it requires openssl and Java keytool).
* scripts/kafka-scram-setup.sh — creates SCRAM users and ACLs inside the Kafka container (run after docker compose up -d).
* connectors/jdbc-postgres-source.json — JDBC source connector config for students table.
* initdb/init.sql — creates students table and inserts sample rows.
* connect-plugins/README.txt — put JDBC connector JAR and Postgres JDBC driver here.
* student-producer/ and student-consumer/ — full Spring Boot 3 Maven projects (Avro schema, pom.xml, Java sources, Dockerfiles) configured to use SASL_SSL and Schema Registry (HTTPS).
* config/server_jaas.conf — broker JAAS config (admin user).
* README.md — step-by-step run instructions.

### Next steps (quick)

1. Unzip: unzip secure-kafka-stack.zip && cd secure-kafka-stack
2. Generate certs: ./scripts/generate_certs.sh (creates ./secrets/kafka.broker.keystore.jks and kafka.broker.truststore.jks)
3. Put connector JARs into connect-plugins/ (JDBC connector + Postgres driver)
4. Start stack: docker compose up -d
5. Create SCRAM users & ACLs: `./scripts/kafka-scram-setup.sh`
6. Register JDBC connector:
`curl -k -X POST -H "Content-Type: application/json" --data @connectors/jdbc-postgres-source.json https://localhost:8083/connectors`
7. Build producer & consumer images and run them (or run mvn package and run jars): see student-producer/ and student-consumer/ READMEs in the zip.

If you want, I can:

Add a wrapper script that automates cert gen, docker up, SCRAM setup, connector registration, and builds/runs the Spring apps.

Or generate the Docker images for the Spring apps and include them as docker save tarballs (makes the zip much larger).