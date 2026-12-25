# Analisi di sicurezza del codice (Lab 7)

## Code Scanning Configuration
- Workflow `.github/workflows/codeql-analysis.yml` (setup *advanced*; il *default setup* è disattivato).
- Trigger: push e pull request su `main`, ogni lunedì alle 04:23 UTC e avvio manuale.
- `github/codeql-action` **v4** (la guida usa v3, deprecata a dicembre 2026), linguaggio `java`, `build-mode: manual` con `./mvnw -B clean compile`, suite `security-and-quality`.
- Permessi minimi: `contents: read` a livello globale; `security-events: write` solo per il job.
- **Quality gate**: dopo l'analisi, uno step interroga l'API di code scanning e fa fallire il job se su `main` ci sono avvisi aperti di gravità *high* o *critical*.

## Secret Scanning Setup
- **Secret Protection** e **push protection** abilitate: un push che contiene un segreto riconosciuto viene bloccato.
- Le credenziali sono lette da variabili d'ambiente o GitHub Secrets; `.env` è in `.gitignore`.

## Dependabot Configuration
- `.github/dependabot.yml`: **maven** settimanale (lunedì 07:00 Europe/Rome, massimo 10 PR, minor e patch raggruppate, major di Spring Boot ignorate), **github-actions** mensile, **docker** settimanale (major ignorate). Prefissi di commit `deps`, `ci`, `docker`.
- `reviewers` non è più supportato: i revisori sono assegnati con `.github/CODEOWNERS`.
- **Automatic dependency submission** abilitata. Senza di essa GitHub legge il `pom.xml` in modo statico: le versioni ereditate da `spring-boot-starter-parent` e tutte le transitive mancavano, e Dependabot mostrava **0 avvisi (falso negativo)**. Con l'albero risolto da Maven ne sono comparsi 114.
- `.github/workflows/dependabot-alerts.yml` (manuale e ogni lunedì) fallisce se ci sono avvisi aperti. `GITHUB_TOKEN` non può leggere gli avvisi (HTTP 403), quindi si usa un **fine-grained PAT** limitato a questo repository, con soli permessi *Dependabot alerts: read* e *Metadata: read*, scadenza 90 giorni, salvato come secret `DEPENDABOT_ALERTS_TOKEN`.
- I workflow avviati da Dependabot non vedono gli Actions secrets: `DB_PASSWORD` è stato aggiunto anche come **Dependabot secret**, così la CI delle sue PR può avviare MySQL.

## Security Integration
- CodeQL è eseguito a ogni push e PR insieme a CI (171 test), Mutation Testing e Docker Build; il quality gate e il Dependabot Alert Check rendono la pipeline rossa in presenza di vulnerabilità aperte.
- Correzioni da CodeQL:
  - **CSRF** riattivato in Spring Security, con token nei form tramite `th:action`;
  - **log injection (CWE-117)**: i dati inseriti dall'utente passano da `LogSanitizer`, testato da `LogSanitizerTest`;
  - codice morto rimosso;
  - l'id preso dall'URL diventa autorevole nelle modifiche admin.
- Correzioni delle dipendenze:
  - Spring Boot **3.1.1 → 3.5.16**;
  - override di `tomcat.version` **10.1.61** e `jackson-bom.version` **2.21.8**;
  - rimosso il driver PostgreSQL inutilizzato (l'app usa MySQL).

## Security Policy
- Le vulnerabilità vanno segnalate in privato al maintainer (@ilary2204) tramite *Security → Report a vulnerability*, non con issue pubbliche.
- Gli avvisi *critical* e *high* si correggono prima del merge (bloccati dal gate); *medium* e *low* entro la settimana successiva.
- Un dismiss richiede sempre una motivazione scritta.
- **Rischi residui**:
  - Spring Boot 3.5 e Spring Framework 6.2 non ricevono più patch OSS: la migrazione a Spring Boot 4 è il passo successivo;
  - `TestDataInitializer` crea all'avvio account demo con password `1`: va disattivato fuori dall'ambiente di sviluppo.
- Il modulo GitHub Skills *Ship with Quality* non è stato svolto: GitHub Code Quality richiede un piano Team o Enterprise.

## Metrics
Rilevati e risolti il 23/12/2026.

**Code scanning (CodeQL): 24 avvisi.**

| Gravità | Totale | Corretti | Dismissed |
|---|---|---|---|
| High | 1 (CSRF) | 1 | 0 |
| Medium | 13 (log injection) | 13 | 0 |
| Note | 10 | 4 | 6 |

I 6 dismiss sono 3 *false positive* (parametri `@ModelAttribute` necessari al binding Thymeleaf) e 3 *won't fix* (liste mutabili richieste da JPA e dai form). Tempo medio di correzione: circa 1 ora.

**Dependabot: 133 avvisi** (114 con Spring Boot 3.1.1, più 19 comparsi con le versioni 3.5.16).

| Gravità iniziale (114) | Avvisi |
|---|---|
| Critical | 20 |
| High | 44 |
| Moderate | 38 |
| Low | 12 |

Come sono stati chiusi:
- 106 chiusi automaticamente dall'aggiornamento a Spring Boot 3.5.16;
- 20 (Tomcat, Jackson, PostgreSQL) corretti con override e rimozione. Chiusi come *inaccurate* con motivazione perché GitHub non li aveva ricalcolati, anche se il grafico mostrava già le versioni corrette;
- 7 *not used*: XsltView, SSE, Jetty reactive, EscapedErrors, matcher di Actuator, OGNL e Log4j non sono usati dall'app.

Tempo di correzione: circa 1,5 ore. Avvisi aperti finali: **0**.

**Secret scanning:** 0 avvisi.