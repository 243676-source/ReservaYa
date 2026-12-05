# Imagen del servicio web REST de ReservaYa (Spring Boot, Java 21).
# Etapa 1: compila el JAR con Maven. Las pruebas ya corrieron en el job de CI, por eso aquí se omiten.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml checkstyle.xml ./
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests -Dcheckstyle.skip=true

# Etapa 2: solo el JRE y el JAR (imagen más pequeña y sin herramientas de compilación).
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 1001 reservaya
COPY --from=build /app/target/*.jar app.jar
USER reservaya
EXPOSE 8080
# Las credenciales (DB_URL, JWT_SECRET, ...) NO van en la imagen: llegan como variables de entorno
# del proveedor (Railway). PORT lo asigna la plataforma; si no existe se usa 8080.
ENTRYPOINT ["sh", "-c", "exec java -Dserver.port=${PORT:-8080} -jar app.jar"]
