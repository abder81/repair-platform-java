# ==========================================
# ÉTAPE 1 : Compilation Maven & Tests
# ==========================================
FROM maven:3.9.6-eclipse-temurin-17 AS builder

WORKDIR /app

# Copier tous les fichiers pom.xml en premier pour mettre en cache les téléchargements Maven
COPY pom.xml .
COPY repair-core-api/pom.xml repair-core-api/
COPY module-auth-shop/pom.xml module-auth-shop/
COPY module-repairs/pom.xml module-repairs/
COPY module-public-tracking/pom.xml module-public-tracking/
COPY module-cash-commission/pom.xml module-cash-commission/
COPY module-loans-devops/pom.xml module-loans-devops/
COPY repair-app-runner/pom.xml repair-app-runner/

RUN mvn dependency:go-offline -B

# Copier le code source de tous les modules et compiler le .jar exécutable
COPY . .
RUN mvn clean package -DskipTests

# ==========================================
# ÉTAPE 2 : Image finale légère d'exécution
# ==========================================
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

# Dossier persistant pour les logos de boutiques uploadés
RUN mkdir -p /app/uploads/logos

# Récupérer uniquement le Fat-JAR généré à l'étape 1
COPY --from=builder /app/repair-app-runner/target/repair-platform.jar app.jar

# Port exposé par notre serveur web Java
EXPOSE 8080

# Lancement de l'application
ENTRYPOINT ["java", "-jar", "app.jar"]