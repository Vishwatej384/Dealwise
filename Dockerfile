FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY backend/pom.xml backend/pom.xml
COPY backend/src backend/src
COPY frontend/dealwise-frontend frontend/dealwise-frontend
RUN mvn --batch-mode --no-transfer-progress -f backend/pom.xml clean verify

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN mkdir -p /app/data && chown -R 10001:10001 /app
COPY --from=build /src/backend/target/dealwise-backend-1.0.0.jar app.jar
USER 10001:10001
ENV DEALWISE_BIND_ADDRESS=0.0.0.0 SPRING_PROFILES_ACTIVE=production
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
