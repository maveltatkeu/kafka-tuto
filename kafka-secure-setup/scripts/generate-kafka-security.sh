#!/bin/bash
set -e

CERTS_DIR="../certs"
mkdir -p $CERTS_DIR
cd $CERTS_DIR

echo "===== Generating CA ====="
keytool -keystore ca.keystore.jks -alias CARoot -keyalg RSA -validity 3650 -genkey -storepass capass -keypass capass -dname "CN=Kafka-CA, OU=Dev, O=MyCompany, L=City, ST=State, C=US"

echo "===== Generating Broker Keystore ====="
keytool -keystore kafka.keystore.jks -alias kafka -validity 3650 -genkey -storepass kafkapass -keypass kafkapass -dname "CN=kafka, OU=Dev, O=MyCompany, L=City, ST=State, C=US"

echo "===== Creating CSR and signing with CA ====="
keytool -keystore kafka.keystore.jks -alias kafka -certreq -file kafka.csr -storepass kafkapass -keypass kafkapass
keytool -keystore ca.keystore.jks -alias CARoot -certreq -file kafka.csr -storepass capass -keypass capass
keytool -keystore kafka.keystore.jks -alias kafka -importcert -file ca.crt -storepass kafkapass -keypass kafkapass

echo "===== Creating Broker Truststore ====="
keytool -keystore kafka.truststore.jks -alias CARoot -import -file ca.crt -storepass trustpass -noprompt

echo "===== Creating SASL Users ====="
docker run --rm -it \
  -e KAFKA_ZOOKEEPER_CONNECT=zookeeper:2181 \
  -v $(pwd):/tmp confluentinc/cp-kafka:7.5.0 \
  kafka-configs --zookeeper zookeeper:2181 \
  --alter --add-config 'SCRAM-SHA-512=[password=studentpass]' \
  --entity-type users --entity-name student

echo "===== Creating ACLs ====="
docker run --rm -it \
  -e KAFKA_ZOOKEEPER_CONNECT=zookeeper:2181 \
  -v $(pwd):/tmp confluentinc/cp-kafka:7.5.0 \
  kafka-acls --authorizer-properties zookeeper.connect=zookeeper:2181 \
  --add --allow-principal User:student --operation Write --topic students
docker run --rm -it \
  -e KAFKA_ZOOKEEPER_CONNECT=zookeeper:2181 \
  -v $(pwd):/tmp confluentinc/cp-kafka:7.5.0 \
  kafka-acls --authorizer-properties zookeeper.connect=zookeeper:2181 \
  --add --allow-principal User:student --operation Read --topic students

echo "===== Done! Certificates and ACLs are ready in $CERTS_DIR ====="
