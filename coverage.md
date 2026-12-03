# Code Coverage – JaCoCo + CodeCov
 
## Strumenti e configurazione
- **JaCoCo 0.8.16** (`pom.xml`), tre esecuzioni:
  - `prepare-agent`: aggancia l'agente che registra le righe eseguite dai test;
  - `report` (fase `test`): genera HTML e XML in `target/site/jacoco/`;
  - `check` (fase `verify`): applica il **quality gate**.
- **`lombok.config`** con `lombok.addLombokGeneratedAnnotation = true`: getter, setter e builder generati da Lombok sono marcati `@Generated` e JaCoCo li esclude, quindi la percentuale misura solo il codice scritto a mano.
- **CodeCov**: la CI carica `target/site/jacoco/jacoco.xml` con `codecov/codecov-action@v5`, autenticata dal secret `CODECOV_TOKEN` (mai scritto nel codice).
 
## Quality gate
Il gate si applica solo ai package che contengono la logica, cioè quelli testati con i test unitari del Lab 3:
 
| Package | Righe | Branch | Classi |
|---|---|---|---|
| `service.impl` | ≥ 80% | ≥ 75% | 100% |
| `validation.validator` | ≥ 80% | ≥ 75% | 100% |
 
Se un package scende sotto soglia, `./mvnw clean verify` fallisce e la CI diventa rossa.
 
Controller e sicurezza sono esclusi dal gate di proposito. Si verificano con test di integrazione (`@WebMvcTest`, `@SpringBootTest`), non con test unitari con Mockito. Applicare il gate a tutto il progetto avrebbe fatto fallire la build, oppure avrebbe spinto a scrivere test inutili solo per alzare il numero.
 
## Risultati sui package del gate (JaCoCo)
 
| Package | Prima | Dopo |
|---|---|---|
| `service.impl` – righe | 66–67% | **99,6%** (467/469) |
| `service.impl` – branch | 80% | **100%** |
| `validation.validator` – righe | 75% | **83,3%** (10/12) |
 
Test eseguiti in CI: **145** (144 unitari + `contextLoads`), 0 falliti.
 
## Risultati su tutto il progetto (CodeCov)
 
| Cartella | Righe | Coperte | Parziali | Copertura |
|---|---|---|---|---|
| `config` | 23 | 23 | 0 | 100,00% |
| `controller` | 361 | 7 | 0 | 1,94% |
| `exception` | 12 | 4 | 0 | 33,33% |
| `initialize` | 111 | 105 | 1 | 94,59% |
| `model` | 99 | 29 | 9 | 29,29% |
| `security` | 30 | 2 | 0 | 6,67% |
| `service/impl` | 469 | 467 | 0 | 99,57% |
| `validation/validator` | 12 | 10 | 0 | 83,33% |
| `HotelBookingAppApplication` | 3 | 1 | 0 | 33,33% |
| **Totale** | **1120** | **648** | **10** | **57,86%** |
 
## Come leggere i numeri
- **57,86% contro 99,6%**: CodeCov misura tutto il codice, il gate solo la logica. I due valori misurano cose diverse e non si contraddicono.
- **`config` e `initialize` quasi al 100% senza test dedicati**: li esegue `contextLoads`, che nella CI avvia l'intero contesto Spring su MySQL. L'inizializzatore inserisce i dati di esempio. Il codice viene *eseguito*, ma nessuna asserzione ne *verifica* il risultato. È la dimostrazione che la copertura dice cosa è stato eseguito, non cosa è stato controllato: per questo serve il mutation testing (vedi [mutation.md](mutation.md)).
- **`controller` (1,94%) e `security` (6,67%)**: richiedono test di integrazione con MockMvc. Sono il prossimo passo.
- **`model` (29,29%)**: entità JPA. Le righe rimaste sono metodi scritti a mano che i test unitari non usano, perché lavorano con mock e builder.
 
## Righe non coperte nei package del gate
- `RoomServiceImpl.findRoomsByHotelId` (restituisce `null`) e `deleteRoom` (corpo vuoto): non sono implementati e non sono usati. Un test li avrebbe "approvati" nonostante siano sbagliati, quindi non sono testati di proposito.
- Il blocco `catch` di `CardExpiryValidator`: non è raggiungibile. La regex `^(0[1-9]|1[0-2])/\d{2}$` garantisce già un mese tra 01 e 12 e un anno di due cifre, quindi `parseInt` e `YearMonth.of` non possono lanciare eccezioni.
 
## In CI
Lo step `./mvnw -B clean verify` esegue test, report e gate in un solo passaggio, senza rieseguire i test. L'upload su CodeCov ha `fail_ci_if_error: false`: un problema del servizio esterno non deve bloccare la pipeline.
 