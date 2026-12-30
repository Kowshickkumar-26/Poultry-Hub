# ---- Build Stage ----
FROM maven:3.9-eclipse-temurin-21-jammy AS builder
WORKDIR /build

COPY pom.xml ./
COPY src src
RUN mvn -B -DskipTests package

# ---- Runtime Stage ----
FROM eclipse-temurin:21-jre-jammy AS runtime
WORKDIR /app

RUN groupadd --system spring && useradd --system --gid spring spring

COPY --from=builder /build/target/operations-service-1.0.0.jar /app/app.jar
RUN chown spring:spring /app/app.jar

USER spring:spring

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=70.0 -Dserver.address=0.0.0.0"

EXPOSE 8082

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
