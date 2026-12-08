FROM gradle:8.10.2-jdk21 AS builder
WORKDIR /usr/src/app
COPY build.gradle settings.gradle ./
COPY src ./src
RUN gradle bootJar --no-daemon && mv build/libs/*.jar build/libs/application.jar

FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache curl postgresql16-client \
    && addgroup -S spring && adduser -S spring -G spring \
    && mkdir /backups && chown spring:spring /backups
COPY --from=builder /usr/src/app/build/libs/application.jar app.jar
USER spring:spring
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]