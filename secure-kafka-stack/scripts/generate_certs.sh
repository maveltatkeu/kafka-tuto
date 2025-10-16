#!/bin/bash
set -e
# This script generates a self-signed CA, a broker keypair, and creates JKS keystore and truststore files.
# Defaults (change if needed):
PASS=password
CN=kafka

mkdir -p secrets
echo "Generating CA key and cert..."
openssl req -new -x509 -days 3650 -keyout secrets/ca-key.pem -out secrets/ca-cert.pem -nodes -subj "/CN=ca.kafka"

echo "Generating broker key..."
openssl req -newkey rsa:2048 -nodes -keyout secrets/broker-key.pem -out secrets/broker-req.pem -subj "/CN=${CN}"

echo "Signing broker certificate with CA..."
openssl x509 -req -in secrets/broker-req.pem -CA secrets/ca-cert.pem -CAkey secrets/ca-key.pem -CAcreateserial -out secrets/broker-cert.pem -days 3650

echo "Create PKCS12 keystore (broker)"
openssl pkcs12 -export -in secrets/broker-cert.pem -inkey secrets/broker-key.pem -certfile secrets/ca-cert.pem -out secrets/kafka.broker.keystore.p12 -password pass:${PASS} -name broker

echo "Import CA into truststore (JKS)"
keytool -import -noprompt -trustcacerts -alias CARoot -file secrets/ca-cert.pem -keystore secrets/kafka.broker.truststore.jks -storepass ${PASS}

echo "Import PKCS12 into JKS keystore"
keytool -importkeystore -deststorepass ${PASS} -destkeypass ${PASS} -destkeystore secrets/kafka.broker.keystore.jks -srckeystore secrets/kafka.broker.keystore.p12 -srcstoretype PKCS12 -srcstorepass ${PASS} -alias broker

echo "Cleanup intermediate files"
rm -f secrets/broker-req.pem secrets/kafka.broker.keystore.p12

echo "Done. Keystore and truststore are in ./secrets with password '${PASS}'. Use scripts/kafka-scram-setup.sh to create SCRAM users."
