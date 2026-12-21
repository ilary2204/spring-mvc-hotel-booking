# Strategia di test

L'applicazione HotelBookingApp (UI: *Camel Travel*) ha **166 test unitari** scritti con **JUnit 5** e **Mockito**, eseguiti a ogni push dalla pipeline CI: 80 del Lab 3 (descritti qui) e 64 aggiunti nel Lab 4 e 22 nel Lab 5 (vedi [verification.md](verification.md)).

## Strumenti e versioni

Si usano le versioni incluse in `spring-boot-starter-test` di Spring Boot 3.1.1 (**JUnit 5.9.3**, **Mockito 5.3.1**). Forzare JUnit 6.1.3 / Mockito 5.24.0 avrebbe mescolato due versioni della JUnit Platform.

## Cosa si testa

Si testa la **logica**, non getter/setter (generati da Lombok), repository (interfacce Spring Data) e controller (livello web, fuori dallo scopo dei test unitari).

| Componente | Test (Lab 3) | Regole verificate |
|---|---|---|
| `CardExpiryValidator` | 14 | formato `MM/YY`, carta scaduta, mese corrente |
| `AvailabilityServiceImpl` | 13 | niente overbooking, confine "tutte le camere", un record per notte |
| `HotelSearchServiceImpl` | 14 | validazione date, hotel senza duplicati, massimo camere libere |
| `BookingServiceImpl` | 11 | validazione, camere a 0 escluse, ordine di conferma (`InOrder`) |
| `UserServiceImpl` | 15 | username duplicati, password cifrata, cambio password |
| `HotelServiceImpl` | 12 | nomi duplicati, appartenenza di stanze e indirizzo al manager |
| `PaymentServiceImpl` | 1 | dati del pagamento |

I test sono divisi per comportamento (es. `...UpdateTest`, `...UpdateRejectionTest`), ogni file sotto le 200 righe.

## Mock e dati di test

Repository e servizi collaboratori sono mock (`@Mock`, `@InjectMocks`): niente database né contesto Spring. Gli oggetti salvati sono verificati con `ArgumentCaptor`; nei casi di errore si verifica che **nulla** venga salvato (`never()`, `verifyNoInteractions`). La classe `support/TestData` crea hotel, stanze, utenti e prenotazioni sempre nuovi.

## Principi FIRST

- **Fast:** 144 test in pochi secondi, senza DB.
- **Independent:** oggetti nuovi in `@BeforeEach`; `SecurityContextHolder` pulito in `@AfterEach`.
- **Repeatable:** date relative a oggi (`TestData.checkin()`), calcolate una sola volta per test.
- **Self-validating:** solo asserzioni, niente controlli manuali.
- **Thorough:** casi limite (mese corrente, 4 camere su 4, check-out uguale al check-in) e percorsi d'errore, non la sola percentuale di copertura.

## Uso di un agente AI

Test generati con **Claude Code** in IntelliJ e **revisionati** a ogni passo. Correzioni principali:
- date calcolate più volte per test → rischio di fallimento a mezzanotte;
- mancava il caso di confine "prenotare tutte le camere" (un `< 0` → `<= 0` non sarebbe stato rilevato);
- un'asserzione rimossa per risparmiare righe è stata ripristinata;
- una verifica con `argThat` controllava lo stato finale dell'oggetto e non quello al momento della chiamata;
- conteggi di righe riportati in modo errato e un'istruzione non seguita: le affermazioni dell'agente vanno verificate.
  L'agente ha anche corretto la revisione umana (presenza di `Hotel.equals`).

## Bug trovati e corretti (TDD: rosso → verde)

1. **Username duplicati con spazi** (`UserServiceImpl`): il controllo usava lo username non ripulito, il salvataggio il `trim()`. Risultato: errore 500 invece del messaggio "username già registrato". La correzione ha introdotto una **regressione** in `updateLoggedInUser` (metodo di supporto condiviso), individuata e coperta da nuovi test.
2. **Nomi di hotel duplicati** (`HotelServiceImpl`): stesso schema, con `formatText`.
3. **Broken Access Control / IDOR** (`HotelServiceImpl.updateHotelByManagerId`): un manager poteva modificare stanze e indirizzo di **altri hotel** cambiando gli id nascosti nel form. Ora viene verificata l'appartenenza prima di ogni modifica (`AccessDeniedException` → 403). Un test del percorso legittimo verifica che gli update normali funzionino ancora.

## Aggiornamento Lab 4

Per il quality gate di JaCoCo e per uccidere i mutanti di PiTest sono stati aggiunti test per `RoomServiceImpl`, `AddressServiceImpl`, `HotelManagerServiceImpl`, `CustomerServiceImpl` e per i casi mancanti dei servizi esistenti: da 80 a **144** test, senza modificare il codice di produzione. Risultati in [coverage.md](coverage.md) e [mutation.md](mutation.md).

## Limiti noti

- Le transazioni (`@Transactional`) richiedono test di integrazione.
- Alcuni servizi usano `LocalDate.now()`: per test del tutto deterministici servirebbe un `Clock` iniettato.
- Il tipo di stanza arriva da un campo nascosto del form: un manager può alterare le stanze del proprio hotel.
- `Hotel.bookings` non ha `@Builder.Default` (lista `null` se creato con il builder).
- `HotelServiceImpl` e `UserServiceImpl` superano le 200 righe (come nell'originale).

## Esecuzione

```bash
./mvnw test -Dtest="*ServiceImpl*,CardExpiryValidatorTest"   # solo test unitari
./mvnw clean verify                                           # suite completa + gate JaCoCo (richiede MySQL)
```

In CI i report di Surefire sono salvati nell'artefatto `test-reports-<sha>`.
 