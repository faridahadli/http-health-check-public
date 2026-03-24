FROM maven:3.9.12-amazoncorretto-21 AS builder

COPY . .

# Use Maven directly instead of wrapper
RUN mvn clean package -DskipTests

FROM amazoncorretto:21

WORKDIR /app

COPY --from=builder /target/http-health-check-*.jar app.jar

EXPOSE 1212

CMD ["java", "-jar", "app.jar"]