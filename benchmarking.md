# Microbenchmarking – JMH, JU2JMH, AMBER

## Setup
- **JMH 1.37** nella versione estesa di **AMBER** (`jmh-core 1.37-extended`, installata in locale da `libs/`, esclusa da Git).
- Benchmark in `src/jmh/java`, compilati ed eseguiti solo con il profilo Maven **`jmh`**: il plugin *shade* della guida avrebbe sostituito il jar di Spring Boot usato dal Dockerfile, quindi build, CI e Docker restano invariati.
```
mvnw -Pjmh clean test-compile exec:exec "-Dexec.args=-cp %classpath org.openjdk.jmh.Main <benchmark>"
```
- Esecuzione in locale, a PC fermo; risultati salvati in JSON (`-rf json`).

## Metodi e motivazioni
| Benchmark | Metodo | Perché |
|---|---|---|
| `CardExpiryValidationBenchmark` | `CardExpiryValidator.isValid` | gira a ogni pagamento; `String.matches` ricompila la regex a ogni chiamata. **Confronto di implementazioni** |
| `PasswordHashingBenchmark` | BCrypt `encode`/`matches`, forza 10 e 12 | login e registrazione: candidato collo di bottiglia CPU |
| `RoomReservationBenchmark` | controllo anti-overbooking, 7 e 30 notti | **prima/dopo** il refactoring JML del Lab 5 (`RoomStock`) |
| `AmberDynamicHaltBenchmark` | validatore + `StayRules` | warm-up dinamico con `@DynamicHalt(model = "oscnn")` |
| JU2JMH | `StayRulesTest`, `RoomStockTest` | funzioni pure e deterministiche, senza mock |

Configurazione: `@Warmup` 3×1 s, `@Measurement` 5×1 s, `@Fork(2)`, `AverageTime`. BCrypt: 2×2 s, 3×2 s, `@Fork(1)` (un'operazione dura decine di ms).

## Risultati
**Validatore della carta** (ns/op, carta valida / formato errato)
| | Prima | Dopo |
|---|---|---|
| `String.matches` (riferimento) | 197 / 185 | 207 / 188 |
| `Pattern` precompilato (riferimento) | 50 / 35 | 51 / 35 |
| **`validatorIsValid`** | **327 / 187** | **138 / 32** |

`String.matches` è ~4× più lento del `Pattern` precompilato. **Miglioramento applicato**: regex `static final` nel validatore → **2,4×** più veloce con carta valida, **5,8×** con formato errato. I riferimenti invariati confermano condizioni di misura uguali; i 15 test del validatore restano verdi.

**BCrypt**: forza 10 (quella dell'app) **49 ms** per `encode` e per `matches`; forza 12 **195 ms** (4×, come previsto da 2²). È il **collo di bottiglia CPU** di login e registrazione, ma è voluto: rende lenti gli attacchi a forza bruta. Non va ottimizzato.

**Overbooking**: 3,22 → 3,34 ns (7 notti), 8,80 → 9,46 ns (30 notti): il refactoring JML costa **meno di 1 ns**, trascurabile rispetto al salvataggio nel database di ogni notte.

## JU2JMH
- I test JUnit 5 con metodi non `public` vengono **scartati** (il convertitore filtra `isPublic`): resi `public` i due test convertiti. JU2JMH copia anche tutti gli altri sorgenti di test: rimossi.
- Richiede Java 17 (Gradle 7.4).
- 13 benchmark (`-f 1 -wi 3 -i 5`, 1 s): **~145 ns** nei casi validi, **~900 ns** con eccezione. La logica costa < 1 ns: si misura soprattutto l'involucro di JU2JMH (istanza del test a ogni chiamata) e il costo delle eccezioni. Utile come riferimento di regressione, non per metodi così veloci.

## AMBER
Il servizio JPT crashava (`random_device could not be read`): carica TensorFlow prima di PyTorch, combinazione con un bug noto. **Aggirato** importando `torch` per primo all'avvio del container, senza modificare AMBER.

Confronto su `validatorIsValid` (`-f 1`):
| Strategia | Durata | Warm-up | Score (ns/op) |
|---|---|---|---|
| fissa (3×1 s + 5×1 s) | 11 s | 3 | 133,8 ± 5,2 |
| OSCNN / FCN / Rocket, 1 s | ~105 s | 100–101 | 135,1 ± 0,6 / 138,9 ± 0,7 / 134,8 ± 0,8 |
| OSCNN, 100 ms | **14 s** | 101 | 138,3 ± 3,0 |

AMBER interroga il modello solo dopo **100 iterazioni**, poi usa le ultime 100 come misura: tutti i modelli hanno fermato il warm-up al primo controllo. Il costo minimo è quindi **100 × durata dell'iterazione**: conviene con iterazioni brevi o quando non si sa quanto warm-up serve, e dà misure su più campioni (errore minore).

Con `@DynamicHalt` (iterazioni da 100 ms): validatore 134,8 ± 2,1 ns. `stayValidation` dava **0,23 ns**, meno di un ciclo: con input costanti il JIT eliminava la chiamata (**dead code elimination**). Spostati gli input in campi dello stato: **0,45 ns**.

## Lezioni
- I risultati vanno **interpretati**: misure di riferimento, controlli sui valori anomali (0,23 ns) e lettura del codice degli strumenti.
- I veri colli di bottiglia sono BCrypt (voluto) e le query al database, fuori dallo scopo dei microbenchmark.