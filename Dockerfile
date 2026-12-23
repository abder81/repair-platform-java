# Build du projet Maven multi-modules.
# L'application finale est une application Java Swing : ce conteneur sert à
# construire le JAR. L'interface graphique sera lancée sur le poste hôte.
FROM maven:3.9.6-eclipse-temurin-17 AS builder

WORKDIR /workspace

# Copier d'abord les POM pour optimiser le cache Maven.
COPY pom.xml .
COPY repair-core-api/pom.xml repair-core-api/
COPY module-auth-shop/pom.xml module-auth-shop/
COPY module-repairs/pom.xml module-repairs/
COPY module-public-tracking/pom.xml module-public-tracking/
COPY module-cash-commission/pom.xml module-cash-commission/
COPY module-loans-devops/pom.xml module-loans-devops/
COPY repair-app-runner/pom.xml repair-app-runner/

RUN mvn -B dependency:go-offline

# Copier le reste du projet et construire le JAR exécutable.
COPY . .
RUN mvn -B clean package -DskipTests

# Image d'exécution facultative pour vérifier/lancer le JAR en environnement
# disposant d'un serveur graphique. Ce service n'est PAS démarré par Compose.
FROM eclipse-temurin:17-jre AS app
WORKDIR /app
COPY --from=builder /workspace/repair-app-runner/target/repair-platform.jar /app/repair-platform.jar
ENTRYPOINT ["java", "-jar", "/app/repair-platform.jar"]
