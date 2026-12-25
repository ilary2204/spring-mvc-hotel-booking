# Secret Scanning, Vulnerability Management e Code Quality (Lab 8)

## Tool Integration
I tre strumenti sono step del job `Build and Test` in `.github/workflows/ci.yml`, eseguito a ogni push e pull request su `main`. Ognuno fa fallire la pipeline, e la Docker Build parte solo se la CI è verde.

1. **GitGuardian** (`ggshield/actions/secret` v1.57.0), subito dopo il checkout (`fetch-depth: 0`): scansiona i commit del push o della PR e fallisce se trova un segreto. La GitHub App monitora anche il repository e ne ha scansionato tutta la storia.
2. **SonarQube Cloud**, dopo `./mvnw verify`, con *SonarScanner for Maven*, l'alternativa ammessa dalla guida per i progetti Maven: riusa le classi compilate e il report JaCoCo, quindi mostra anche la coverage. L'analisi automatica è disattivata e `sonar.qualitygate.wait=true` blocca la CI se il Quality Gate (*Sonar way*) fallisce.
3. **Snyk**, `snyk test --severity-threshold=high`: analizza l'albero delle dipendenze risolto da Maven. La CLI è installata sul runner con `snyk/actions/setup`, perché l'action Docker `snyk/actions/maven*` riceveva il `JAVA_HOME` del runner, che nel container non esiste.

I token `GITGUARDIAN_API_KEY`, `SNYK_TOKEN` e `SONAR_TOKEN` sono GitHub Secrets; quelli di Snyk e SonarQube scadono dopo 90 giorni. Le action di terze parti sono fissate a uno SHA di commit, con la versione nel commento.

## Security Findings
**GitGuardian**: 2 incidenti nella storia del progetto, nessuno reale.
- `NewSecret2` in `UserServiceImplResetPasswordTest` è una password fittizia di un test unitario.
- Le credenziali degli account demo in `TestDataInitializer` (password `1`) servono solo allo sviluppo locale; il rischio è già documentato in `security.md`.
- Entrambi chiusi come *test credential*. Altri 3 incidenti (AWS, MongoDB, password) sono segreti finti, messi apposta nei repository degli esercizi GitHub Skills.

**Snyk**: 91 dipendenze analizzate, **40 vulnerabilità sopra soglia (7 critical, 33 high)**, mentre Dependabot ne mostrava 0. Snyk ha un database proprio e segnala anche Tomcat 10.1.61 e Jackson 2.21.8.
- **Corrette 2** (critical, Expression Language Injection): Thymeleaf portato a `3.1.6.RELEASE` con la proprietà `thymeleaf.version`.
- **Accettate 38** (5 critical, 33 high) nel file `.snyk`. Snyk le corregge solo con Spring Boot 4 (Spring Framework 7, Spring Security 7, Tomcat 11). Ogni voce ha un motivo e scade il 25/03/2027, poi Snyk la segnala di nuovo.
- Ho scelto di non migrare ora: il passaggio richiede modifiche estese a `src/main`, ai test e ai lab precedenti. È il prossimo passo pianificato.
- Risultato in CI: **Open 0**, Ignored 38.

**SonarQube Cloud**: 13 issue, tutte risolte.
- 10 *"Use full commit SHA hash"* (High): action di terze parti fissate a SHA.
- 1 *"untrusted code executed from a fork"* (High), un rischio reale. `docker-build.yml` è avviato da `workflow_run` e usa i secret di Docker Hub, e il filtro `branches: [main]` controlla solo il nome del branch: una PR da fork con branch `main` avrebbe pubblicato il codice della fork. Ora il job parte solo se la CI è stata avviata da un `push` di questo repository.
- 1 *"make BookingInitiationDTO serializable"* (Medium): il DTO è salvato nella sessione HTTP, quindi lui e `RoomSelectionDTO` ora implementano `Serializable`.
- 1 *"user enumeration"* (hotspot): *false positive*, perché `resetPassword` prende lo username dalla sessione autenticata e non da un input.

## Code Quality Metrics

| Metrica (SonarQube Cloud) | Analisi automatica | Prima analisi CI | Dopo le correzioni |
|---|---|---|---|
| Quality Gate | non calcolato | Failed (Security Rating) | **Passed** |
| Issues aperte | 17 | 13 | **0** |
| Security rating | C | C | **A** |
| Coverage | non disponibile | 55,5% | 55,5% |
| Duplicazioni | 10,7% | 2,2% | 2,2% |
| Righe di codice | 5,4k | 3,7k | 3,7k |

Con l'analisi dalla CI SonarQube separa codice, test e file generati: per questo cambiano righe e duplicazioni e compare la coverage. Il 55,5% riguarda tutto il codice; resta attivo anche il gate JaCoCo della CI.

## Lessons Learned
- **Strumenti diversi danno risultati diversi**: per Dependabot c'erano 0 vulnerabilità, per Snyk 40, e l'import di Snyk da GitHub, che legge il `pom.xml` senza Maven, ignorava gli override. Serve analizzare l'albero risolto e incrociare più fonti.
- **Il secret scanning guarda la storia**: GitGuardian ha trovato credenziali del 2023 dell'autore originale. Un segreto resta nei commit anche dopo essere stato cancellato, quindi va revocato e non solo rimosso.
- **La pipeline è codice da proteggere**: i problemi più gravi di SonarQube riguardavano i workflow (action non fissate, codice di fork con i secret).
- **Accettare un rischio è una decisione**: va motivata, limitata nel tempo e tracciata nel repository (`.snyk`), non nascosta abbassando la soglia.
- **I gate automatici rendono la sicurezza continua**: ogni push viene controllato e la Docker Build parte solo se tutto è verde.