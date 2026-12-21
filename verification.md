# Verifica formale – JML + OpenJML

## Setup
- **OpenJML 21.0.29** (release Ubuntu 24.04) in **WSL/Ubuntu** su Windows, con il suo JDK 21 incluso.
- **RAC** eseguito con `openjml-run`: il solo `jmlruntime.jar` non basta (manca la classe `bigint` dell'aritmetica delle specifiche).
- **Lombok**: delombok in `target/delombok` con `lombok.jar` 1.18.48, perché la 1.18.28 del progetto non funziona con Java 21. Classpath da `mvnw dependency:build-classpath`.

```bash
openjml -esc src/main/java/edu/sabanciuniv/hotelbookingapp/rules/*.java
openjml -rac -d target/rac src/main/java/edu/sabanciuniv/hotelbookingapp/rules/*.java jml/RacDemo.java
openjml-run -cp target/rac RacDemo
java -jar lombok.jar delombok src/main/java -d target/delombok --classpath "$CP"
openjml -esc --nullable-by-default -cp "$CP:target/classes" target/delombok/.../model/Availability.java
```

## Componenti scelti
I service dipendono da Spring, repository e lambda, su cui ESC dà soprattutto avvisi dello strumento. Seguendo la guida (*service logic, data validation*) le regole di business sono state **estratte** nel package `rules`, senza framework e **usato dai service**; il JML è stato applicato anche a un'entità esistente con Lombok:

| Classe | Usata da |
|---|---|
| `rules.StayRules` | `BookingServiceImpl`, `HotelSearchServiceImpl` (prima la regola era duplicata) |
| `rules.CardExpiryRules` | `CardExpiryValidator` |
| `rules.RoomStock` | `AvailabilityServiceImpl.updateAvailabilities` |
| `model.Availability` | entità JPA con Lombok |

"Oggi" e il mese corrente sono parametri, non più `LocalDate.now()`.

## Specifiche aggiunte
- **`StayRules.validateStay`**: `normal_behavior` se `today <= checkin && checkin < checkout`; `exceptional_behavior` con `signals_only IllegalArgumentException` negli altri casi.
- **`CardExpiryRules.isNotExpired`** (`pure`): precondizioni `1 <= month <= 12`; postcondizione in mesi totali (`year*12 + month >= currentYear*12 + currentMonth`), diversa dal codice, così ESC ne dimostra l'equivalenza.
- **`RoomStock`**: invariante `available >= 0`; costruttore normale/eccezionale; `canReserve` (`pure`, `\result <==> count <= available`); `reserve` con precondizione `0 < count <= available`, `assignable available` e postcondizione `available == \old(available) - count`.
- **`Availability`**: invariante `availableRooms >= 0`; costruttore (usato dal builder) e `setAvailableRooms` con comportamento normale/eccezionale.

## Risultati ESC
| Giro | Esito | Interpretazione e azione |
|---|---|---|
| `rules` 1 | errore: `this` in `assignable` del costruttore | **specifica errata**: i campi del nuovo oggetto sono già assegnabili → clausola rimossa |
| `rules` 2 | `signals_only` non dimostrabile in `RoomStock` | **limite dello strumento**: la concatenazione nel messaggio usa librerie senza specifica completa → messaggio costante |
| `rules` 3 | **nessun avviso** | tutto dimostrato |
| `Availability` 1 | 108 avvisi | `NullField` (JML è *non-null* per default), `toString`/`hashCode` (specifiche di `Object`), classi collegate verificate inutilmente |
| `Availability` 2 | 1 avviso: invariante violabile all'uscita del costruttore generato da Lombok | **difetto reale**: `@AllArgsConstructor`/builder accettava camere negative |
| `Availability` 3 | **nessun avviso** | costruttore (con `@Builder`) e setter scritti a mano con controllo e specifica |

## Risultati RAC
`jml/RacDemo.java` (fuori dall'applicazione) esegue tre gruppi di chiamate:
1. **corrette** → nessun messaggio;
2. **eccezioni previste** (check-in nel passato, `new RoomStock(-1)`) → nessun messaggio;
3. **violazioni volute** → RAC segnala `JML precondition is false` per `isNotExpired` con mese 13, per `reserve(0)` e per `reserve(5)` su 4 camere; in quest'ultimo caso anche `JML invariant is false on leaving method reserve` e a ogni uso successivo dell'oggetto.

Compilato con `javac`, lo stesso programma stampa `disponibili = -1` **senza avvisi**: lo stato corrotto passa inosservato.

## Esito
- **Verificate con ESC** (per tutti gli input): tutte le specifiche di `StayRules`, `CardExpiryRules`, `RoomStock` e l'invariante di `Availability`.
- **Controllate con RAC**: precondizioni e invariante di `RoomStock` e `CardExpiryRules`.
- **Test**: 22 nuovi test unitari (166 in totale); PiTest 182/184 mutanti uccisi (99%), test strength 100%.

## Lezioni apprese
- Un fallimento di ESC va **interpretato**: qui un errore di specifica, due limiti dello strumento e un difetto reale.
- Il codice legato ai framework si verifica male: estrarre le regole le rende verificabili e migliora il design.
- Lombok nasconde il codice da verificare: solo dopo il delombok si è visto che il costruttore generato violava l'invariante.
- **Limite residuo**: Hibernate scrive i campi via reflection, quindi dati non validi già nel database non passano dai controlli: servirebbe un vincolo `CHECK` sulla colonna.
 