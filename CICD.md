# Pipeline CI/CD

La pipeline di integrazione continua è definita in [`.github/workflows/ci.yml`](.github/workflows/ci.yml) ed è eseguita da GitHub Actions.

## Quando parte

La pipeline si attiva a ogni `push` e a ogni `pull_request` verso i branch `main` e `master`. Ogni modifica viene quindi compilata e testata automaticamente prima di essere integrata, riducendo il tempo che passa tra l'introduzione di un bug e la sua scoperta. Un `timeout-minutes` di 15 minuti evita esecuzioni bloccate all'infinito.

## Database di test

L'applicazione usa MySQL. Nella pipeline, il blocco `services` avvia un container **MySQL 8.0** temporaneo, creato da zero a ogni esecuzione e distrutto alla fine. Un *health check* (`mysqladmin ping`) fa attendere la pipeline finché il database non è pronto. I test girano quindi sempre su un database pulito e dello stesso tipo di quello usato in produzione.

## Fasi del job `build-and-test`

| # | Step | Cosa fa |
|---|------|---------|
| 1 | Checkout code | Scarica il codice del commit da verificare (`actions/checkout@v4`). |
| 2 | Set up JDK 17 | Installa Java 17 (Temurin) e attiva la cache delle dipendenze Maven (`actions/setup-java@v4`). |
| 3 | Build and run tests | Esegue `./mvnw -B clean verify`: compila, esegue i test JUnit collegandosi al MySQL di test e crea il JAR. Se un test fallisce, la pipeline fallisce. |
| 4 | Upload JAR artifact | Se tutto è andato bene, salva il JAR con nome legato all'hash del commit. |

## Come la pipeline garantisce la riproducibilità della build

- **Ambiente effimero e standardizzato:** ogni esecuzione avviene su una macchina virtuale nuova (`ubuntu-latest`) con un database nuovo. Non ci sono configurazioni locali nascoste, il che elimina il problema del "funziona sulla mia macchina".
- **Versioni fissate:** Java `17` (Temurin), MySQL `8.0` e le action bloccate sulla versione principale (`@v4`).
- **Maven Wrapper:** la build usa `./mvnw`, che scarica sempre la stessa versione di Maven definita nel progetto, invece di quella eventualmente installata sulla macchina.
- **Dipendenze dichiarate:** tutte le librerie sono nel `pom.xml`, con versioni gestite dal parent Spring Boot 3.1.1. La cache Maven accelera la build e si invalida quando il `pom.xml` cambia.
- **Build pulita e non interattiva:** `clean` riparte sempre da zero e `-B` (batch mode) non richiede interazione.
- **Artefatto tracciabile:** il JAR porta nel nome lo SHA del commit, quindi ogni artefatto è riconducibile esattamente al codice da cui è stato prodotto.
## Come la pipeline garantisce la qualità del codice

- **Verifica automatica a ogni modifica:** nessuna modifica arriva su `main` senza essere stata compilata e testata. Un errore di compilazione o un test fallito rende rossa la pipeline.
- **Feedback rapido:** il risultato è visibile in pochi minuti nella scheda *Actions* e direttamente nelle pull request.
- **Base per i controlli successivi:** la pipeline è il punto in cui verranno aggiunti copertura del codice (JaCoCo), mutation testing (PiTest), build dell'immagine Docker e analisi di sicurezza.
## Sicurezza della pipeline e gestione dei segreti

- **Minimo privilegio:** il blocco `permissions` concede al `GITHUB_TOKEN` solo `contents: read`. La pipeline può leggere il codice ma non modificarlo.
- **Nessuna credenziale nel codice:** in origine `application.properties` conteneva la password del database in chiaro. Ora le credenziali sono lette da variabili d'ambiente (`DB_HOST`, `DB_USERNAME`, `DB_PASSWORD`). In CI la password è salvata come **GitHub Secret** cifrato (`DB_PASSWORD`) e passata con `${{ secrets.DB_PASSWORD }}`, quindi non compare né nel codice né nel workflow.
## Esecuzione in locale

Con un MySQL locale attivo:

```powershell
$env:DB_PASSWORD="<password>"
.\mvnw.cmd clean verify
```

Su Linux/macOS: `DB_PASSWORD=<password> ./mvnw clean verify`.
 