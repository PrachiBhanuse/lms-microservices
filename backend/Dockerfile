# Multi-stage Dockerfile for any LMS Spring Boot microservice
# Build: docker build --build-arg SERVICE=user-role-service -t lms-user-role-service .
FROM maven:3.9.6-eclipse-temurin-17 AS build
ARG SERVICE
WORKDIR /app
COPY pom.xml .
COPY common-security/pom.xml common-security/pom.xml
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY auth-service/pom.xml auth-service/pom.xml
COPY user-role-service/pom.xml user-role-service/pom.xml
COPY course-service/pom.xml course-service/pom.xml
COPY common-security/src common-security/src
COPY ${SERVICE}/src ${SERVICE}/src
RUN mvn -pl ${SERVICE} -am clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
ARG SERVICE
WORKDIR /app
COPY --from=build /app/${SERVICE}/target/*.jar app.jar
EXPOSE 8080 8081 8082 8083
ENTRYPOINT ["java", "-Xmx256m", "-XX:MaxMetaspaceSize=128m", "-Xss512k", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-jar", "app.jar"]
