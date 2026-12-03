# Convive: imagen para desplegar en Render (ADR-001). El desarrollo y las pruebas no usan Docker.

# Etapa 1: compilar el jar con el Maven Wrapper del proyecto (las pruebas corren en el computador,
# contra PostgreSQL local, antes de subir los cambios).
FROM eclipse-temurin:21-jdk AS compilacion
WORKDIR /app
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q -DskipTests package && cp target/convive-*.jar app.jar

# Etapa 2: solo el JRE y el jar.
FROM eclipse-temurin:21-jre
WORKDIR /app
ENV TZ=America/Bogota \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"
RUN useradd --system --uid 1001 convive
COPY --from=compilacion /app/app.jar app.jar
USER convive
EXPOSE 8080
# Render entrega PORT; application.properties lo lee con server.port=${PORT:8080}.
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
