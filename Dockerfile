FROM eclipse-temurin:17-jdk-alpine

WORKDIR /app

COPY target/universal-cart-service.jar /app/universal-cart-service.jar

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "universal-cart-service.jar"]
