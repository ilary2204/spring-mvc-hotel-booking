# ---------- Fase 1: compilazione ----------
# Immagine con Maven e Java 17, versione esplicita (niente :latest)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# Prima solo il pom.xml: le dipendenze vengono scaricate e messe in cache.
# Se cambia solo il codice, questo livello viene riusato.
COPY pom.xml .
RUN mvn -B dependency:go-offline

# Poi il codice sorgente e la compilazione del JAR
COPY src ./src
RUN mvn -B package -DskipTests

# ---------- Fase 2: esecuzione ----------
# Immagine leggera: solo il JRE, senza Maven né compilatore
FROM eclipse-temurin:17-jre-jammy

# curl serve per l'healthcheck; installato e ripulito in un solo RUN
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

# Utente senza privilegi: il container NON gira come root
RUN useradd --system --create-home appuser
WORKDIR /app

# COPY (non ADD): prende solo il JAR dalla fase di compilazione
COPY --from=build /build/target/HotelBookingApp-0.0.1-SNAPSHOT.jar app.jar
RUN chown appuser:appuser app.jar
USER appuser

EXPOSE 8080

# Docker controlla ogni 30s che l'app risponda
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD curl -f http://localhost:8080/ || exit 1

# Forma exec (con le parentesi quadre)
ENTRYPOINT ["java", "-jar", "app.jar"]