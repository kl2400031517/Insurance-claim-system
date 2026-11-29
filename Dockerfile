# Builds every microservice once, then packages each runnable jar into its own image.
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /build

COPY pom.xml .
COPY eureka-server/pom.xml eureka-server/
COPY api-gateway/pom.xml api-gateway/
COPY policy-service/pom.xml policy-service/
COPY claim-service/pom.xml claim-service/
COPY settlement-service/pom.xml settlement-service/
COPY eureka-server/src eureka-server/src
COPY api-gateway/src api-gateway/src
COPY policy-service/src policy-service/src
COPY claim-service/src claim-service/src
COPY settlement-service/src settlement-service/src
COPY docker/maven-settings.xml /root/.m2/settings.xml

RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-jammy AS runtime-base
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
ENTRYPOINT ["java", "-jar", "/app/app.jar"]

FROM runtime-base AS eureka-server
COPY --from=build /build/eureka-server/target/eureka-server-1.0.0-SNAPSHOT.jar /app/app.jar
EXPOSE 8761

FROM runtime-base AS api-gateway
COPY --from=build /build/api-gateway/target/api-gateway-1.0.0-SNAPSHOT.jar /app/app.jar
EXPOSE 8080

FROM runtime-base AS policy-service
COPY --from=build /build/policy-service/target/policy-service-1.0.0-SNAPSHOT.jar /app/app.jar
EXPOSE 8081

FROM runtime-base AS claim-service
COPY --from=build /build/claim-service/target/claim-service-1.0.0-SNAPSHOT.jar /app/app.jar
EXPOSE 8082

FROM runtime-base AS settlement-service
COPY --from=build /build/settlement-service/target/settlement-service-1.0.0-SNAPSHOT.jar /app/app.jar
EXPOSE 8083
