# Packs a finished JAR, run ./mvnw package first.
FROM eclipse-temurin:27-jre AS builder
WORKDIR /builder
COPY target/doma-backend-*.jar application.jar
RUN java -Djarmode=tools -jar application.jar extract --layers --destination extracted

FROM eclipse-temurin:27-jre
WORKDIR /application
# From the least to the most frequently changed layer
COPY --from=builder /builder/extracted/dependencies/ ./
COPY --from=builder /builder/extracted/spring-boot-loader/ ./
COPY --from=builder /builder/extracted/snapshot-dependencies/ ./
COPY --from=builder /builder/extracted/application/ ./
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "application.jar"]
