## Instructions Détaillées : Génération du CA avec OpenSSL

**Outil et Prérequis**

* **Outil** : OpenSSL (nécessaire pour générer les clés et les certificats).

### Étape 1 : Créer la Clé Privée du CA

Cette commande crée la clé privée pour ton Autorité de Certification. Garde ce fichier secret !

**Bash**

**_#Génère une clé privée (2048 bits) et la protège avec un mot de passe_**
`openssl req -new -x509 -keyout ca-key.pem -out ca-cert.pem -days 3650 -subj "
/CN=Kafka-Root-CA/OU=DevOps/O=MonOrganisation/L=Localhost/ST=None/C=FR"`

| Paramètre            | Explication                                                                                     |  
|:---------------------|:------------------------------------------------------------------------------------------------| 
| `-new -x509`         | Crée un nouveau certificat auto-signé (c'est notre CA).                                         | 
| `-keyout ca-key.pem` | Le nom du fichier qui contiendra la clé privée du CA.                                           |
| `-out ca-cert.pem`   | Le nom du fichier qui contiendra le certificat public du CA. C'est le fichier que tu cherches ! |
| `-days 3650`         | Le certificat sera valide pendant 10 ans.                                                       |
| `-subj "..."`        | Définit les informations du sujet (CN=Common Name, O=Organisation, etc.).                       | 

Après cette étape, tu auras deux fichiers clés :

`ca-cert.pem` : Le **certificat public** que tu importeras dans le Truststore de tes applications Spring Boot et de tes
brokers.

`ca-key.pem` : La **clé privée** utilisée pour signer les certificats de tes brokers (ne la partage jamais).

### Étape 2 : Créer le Truststore pour Kafka Brokers (Optionnel mais recommandé)

Les brokers Kafka ont besoin de faire confiance aux autres brokers et à eux-mêmes. Nous allons créer un Truststore (au
format JKS) qui contiendra ce certificat CA.

**Génération du Truststore (via keytool) :**

Bash

**_#Importer le certificat public du CA dans le Truststore des Brokers_**
`keytool -import -trustcacerts -file ca-cert.pem -alias CA_Kafka -keystore server.truststore.jks -storepass mon_mot_de_passe_truststore -noprompt`

Ce fichier server.truststore.jks sera utilisé par tous tes brokers Kafka dans leur fichier server.properties.

