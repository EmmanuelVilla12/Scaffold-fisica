FROM eclipse-temurin:21-jdk-alpine
# NOTE: If the Java base image already provides the user and its permissions, remove this line
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
WORKDIR /app
# El jar se genera antes con: ./gradlew build (contexto = raíz de crediya-autenticacion)
COPY applications/app-service/build/libs/crediya-autenticacion-ms.jar crediya-autenticacion-ms.jar
# NOTE: If the Java base image already provides the user and its permissions, remove this line
RUN chown -R appuser:appgroup /app
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -XX:+ExitOnOutOfMemoryError -XX:+HeapDumpOnOutOfMemoryError -Djava.security.egd=file:/dev/./urandom"
# Replace with a non-root user to avoid running the container with excessive privileges
USER appuser
ENTRYPOINT [ "/bin/sh", "-c", "/opt/java/openjdk/bin/java $JAVA_OPTS  -jar /app/crediya-autenticacion-ms.jar" ]
