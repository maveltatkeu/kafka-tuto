#### Run Everything in One Command

1. Make script executable:

`chmod +x scripts/generate-kafka-security.sh`
2. Generate all certificates, keystores, SASL users, and ACLs:

`./scripts/generate-kafka-security.sh`

3. Launch Kafka cluster:

`docker-compose up -d`


#### ✅ Now you have:
* A secure Kafka cluster with SSL/TLS
* SASL/SCRAM authentication
* ACLs for student user
* All certificates and keystores generated automatically