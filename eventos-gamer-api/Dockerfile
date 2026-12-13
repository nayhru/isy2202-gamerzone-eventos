# Imagen mínima solo con el JRE; la aplicación corre con un usuario sin privilegios (no root).
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY target/eventos-gamer-api-0.0.1-SNAPSHOT.jar app.jar
USER app
EXPOSE 8444
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
