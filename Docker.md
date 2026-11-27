# Containerizzazione

HotelBookingApp (UI: *Camel Travel*) è containerizzata con Docker e orchestrata con Docker Compose insieme a MySQL. L'immagine è pubblicata su DockerHub (`ily04/hotel-booking`).

## Dockerfile

Build multi-stage: la prima fase compila il JAR con Maven, la seconda contiene solo il JRE e il JAR.

```dockerfile
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B package -DskipTests
 
FROM eclipse-temurin:17-jre-jammy
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
RUN useradd --system --create-home appuser
WORKDIR /app
COPY --from=build /build/target/HotelBookingApp-0.0.1-SNAPSHOT.jar app.jar
RUN chown appuser:appuser app.jar
USER appuser
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD curl -f http://localhost:8080/ || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
```

## docker-compose.yml

```yaml
services:
  db:
    image: mysql:8.0
    restart: on-failure
    environment:
      MYSQL_ROOT_PASSWORD: ${MYSQL_ROOT_PASSWORD}
      MYSQL_DATABASE: hotel_booking
      MYSQL_USER: ${DB_USERNAME}
      MYSQL_PASSWORD: ${DB_PASSWORD}
    volumes: [ "db_data:/var/lib/mysql" ]
    healthcheck:
      test: ["CMD-SHELL", "mysqladmin ping -h localhost -u root -p$$MYSQL_ROOT_PASSWORD --silent"]
      interval: 10s
      retries: 10
  web:
    build: .
    restart: on-failure
    depends_on: { db: { condition: service_healthy } }
    environment: { DB_HOST: db, DB_USERNAME: "${DB_USERNAME}", DB_PASSWORD: "${DB_PASSWORD}" }
    ports: [ "8080:8080" ]
volumes:
  db_data:
```
*(versione abbreviata; il file completo è nel repository)*

## Anti-pattern evitati

- **Nessun segreto nel codice:** le password stanno in `.env`, escluso da Git con `.gitignore`; in CI si usano i GitHub Secrets.
- **Niente `:latest`** nelle immagini base: versioni esplicite (`maven:3.9-…-17`, `eclipse-temurin:17-jre`, `mysql:8.0`).
- **`COPY` invece di `ADD`.**
- **Niente root:** l'app gira come `appuser`; MySQL è usato con un utente dedicato (`hotel_user`), non `root`.
- **Un solo `RUN` per `apt-get`**, con `--no-install-recommends` e pulizia della cache.
- **`CMD`/`ENTRYPOINT` in forma exec.**
- **Porta del DB non esposta** all'host: MySQL è raggiungibile solo dall'app.
- **`.dockerignore`** esclude `target/`, `.git/`, `.idea/`.
  Rispetto al riferimento SorrentoMarina, che gira come root e non ha healthcheck né un servizio database, sono stati aggiunti `USER`, `HEALTHCHECK`, servizio MySQL, volume con nome e `restart`.

## Esperimento di resistenza ai guasti

- **DB fermato** (`docker compose stop db`): `web` resta attivo; le richieste che usano il DB attendono circa 30 s (timeout HikariCP) e falliscono. `web` risulta comunque *healthy*: l'healthcheck controlla solo la home, quindi è superficiale (miglioramento: `/actuator/health`).
- **DB riavviato:** l'app si riconnette da sola, senza riavvio.
- **`docker compose down` + `up`:** container e rete eliminati, ma i dati (utenti e prenotazioni) sono rimasti nel volume `db_data`.
- **`kill 1` nel container `web`:** `restart: on-failure` lo riavvia automaticamente.
- **Bug scoperto da Docker:** i template usavano `~{/layout/...}`; dal JAR lo slash iniziale rompe la risoluzione e causava un loop di redirect. In IntelliJ non si vedeva ("funziona sulla mia macchina"). Corretto in `~{layout/...}`.
## Workflow di riferimento (SorrentoMarina)

1. **Attivazione:** `workflow_run` su "CI/CD Pipeline" (`completed`) + `if: conclusion == 'success'`. Difetto: con `workflow_dispatch` l'`if` è falso e il job viene saltato.
2. **Credenziali:** `docker/login-action` con `secrets.DOCKER_USERNAME`/`DOCKER_PASSWORD`, mascherati nei log.
3. **Multipiattaforma:** `linux/amd64` e `linux/arm64` (PC/server e Mac Apple Silicon, server ARM): stesso artefatto ovunque.
4. **Cache:** `~/.m2` per Maven e `type=gha` per i livelli Docker.
5. **Metadati:** `docker/metadata-action` genera tag e label OCI, ma i tag sono fissi (`latest`, `jakarta-ee10`) e quindi non tracciabili.
## Il nostro `docker-build.yml`

Parte dopo il workflow `CI` con successo (o a mano, correggendo il difetto sopra), fa il checkout del commit testato (`head_sha`), costruisce per amd64/arm64 con cache e pubblica i tag `latest` e **hash del commit** (immagine tracciabile e immutabile). `permissions: contents: read`. Il token DockerHub ha permessi Read & Write e una scadenza.