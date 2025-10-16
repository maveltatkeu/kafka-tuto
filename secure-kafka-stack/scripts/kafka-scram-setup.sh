#!/bin/bash
set -e
# Run this from the host after docker compose up - it execs into the kafka container and creates SCRAM users and ACLs.
# Default passwords used: admin/admin-secret, appuser/apppass, connectuser/connectpass
KAFKA_CONTAINER=kafka
BOOTSTRAP=kafka:9092
ADMIN_USER=admin
ADMIN_PASS=admin-secret

docker exec -it ${KAFKA_CONTAINER} bash -c "kafka-configs --bootstrap-server ${BOOTSTRAP} --alter --add-config 'SCRAM-SHA-512=[password=${ADMIN_PASS}]' --entity-type users --entity-name ${ADMIN_USER}"

# create appuser
docker exec -it ${KAFKA_CONTAINER} bash -c "kafka-configs --bootstrap-server ${BOOTSTRAP} --alter --add-config 'SCRAM-SHA-512=[password=apppass]' --entity-type users --entity-name appuser"

# create connect user (optional)
docker exec -it ${KAFKA_CONTAINER} bash -c "kafka-configs --bootstrap-server ${BOOTSTRAP} --alter --add-config 'SCRAM-SHA-512=[password=connectpass]' --entity-type users --entity-name connectuser"

# Give appuser read/write to students topic (if created)
docker exec -it ${KAFKA_CONTAINER} bash -c "kafka-acls --bootstrap-server ${BOOTSTRAP} --add --allow-principal User:appuser --operation Read --topic students-students"
docker exec -it ${KAFKA_CONTAINER} bash -c "kafka-acls --bootstrap-server ${BOOTSTRAP} --add --allow-principal User:appuser --operation Write --topic students-students"

echo "SCRAM users and ACLs created."
