
# Étape 1 : construire l'application avec Maven
FROM maven:3.9.6-eclipse-temurin-17 AS build

WORKDIR /app


COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# Étape 2 : exécuter l'application (JRE léger, utilisateur non root)
FROM eclipse-temurin:17-jre

WORKDIR /app

RUN groupadd --system app && useradd --system --gid app --no-create-home app

COPY --from=build --chown=app:app /app/target/ia-service-0.0.1-SNAPSHOT.jar app.jar

USER app

EXPOSE 8084

ENTRYPOINT ["java", "-jar", "app.jar"]
