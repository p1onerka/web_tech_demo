FROM eclipse-temurin:21-jre-jammy
ARG MODULE
ARG JAR_FILE=${MODULE}/target/${MODULE}-0.0.1-SNAPSHOT.jar

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY ${JAR_FILE} app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
