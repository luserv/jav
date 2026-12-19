FROM node:24-alpine AS web
WORKDIR /web
COPY web/package.json web/package-lock.json ./
RUN npm ci
COPY web .
RUN npm run build

FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -B -q dependency:go-offline
COPY src src
COPY --from=web /web/dist src/main/resources/static
# Tests run before the image build (mvnw verify), not inside it.
RUN ./mvnw -B -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
# The base image lags behind Alpine security fixes.
RUN apk upgrade --no-cache
# Application Insights agent. It stays off unless APPLICATIONINSIGHTS_CONNECTION_STRING is set.
ADD --chmod=644 --checksum=sha256:a9b07058abd6520b8a5c9d94602d9e8003212beb6bce99777780fa08a958097a \
    https://repo1.maven.org/maven2/com/microsoft/azure/applicationinsights-agent/3.7.11/applicationinsights-agent-3.7.11.jar /agent.jar
COPY --from=build /src/target/api-*.jar /app.jar
# The pipeline waits until the app reports this version.
ARG APP_VERSION=local
ENV APP_VERSION=$APP_VERSION
USER 1001
EXPOSE 8080
ENTRYPOINT ["java", "-javaagent:/agent.jar", "-jar", "/app.jar"]
