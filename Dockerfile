# ---------- Etapa 1: build ----------
# Se compila dentro de un contenedor con JDK 21 para no depender de que el
# host tenga Maven ni la version correcta de Java instalada.
# Se fija la version exacta (no el tag flotante "21-jdk") para que el build
# sea reproducible: un rebuild dentro de meses usa la misma imagen base.
FROM eclipse-temurin:21.0.13.1_2-jdk AS build
WORKDIR /workspace

# Primero solo el wrapper y el pom.xml para aprovechar la cache de capas de
# Docker: si las dependencias no cambian, "mvnw dependency:go-offline" no se
# vuelve a ejecutar aunque cambie el codigo fuente.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q dependency:go-offline

COPY src ./src
RUN ./mvnw -q package -DskipTests && cp target/franquicias-api.jar /workspace/app.jar

# ---------- Etapa 2: runtime ----------
# Imagen final liviana: solo el JRE, sin herramientas de build.
FROM eclipse-temurin:21.0.13.1_2-jre-alpine
WORKDIR /app

RUN addgroup -S spring && adduser -S spring -G spring
COPY --from=build /workspace/app.jar app.jar
RUN chown spring:spring app.jar
USER spring

EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=30s --retries=5 \
    CMD wget -qO- http://localhost:8080/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
