# Mutation Testing – PiTest
 
## Perché
La copertura dice quali righe i test **eseguono**, non se i test **se ne accorgerebbero** in caso di errore. PiTest introduce piccoli errori nel codice (i *mutanti*), per esempio `>` al posto di `>=`, un `return null` o una chiamata rimossa, e rilancia i test:
- se almeno un test fallisce, il mutante è **ucciso** (bene);
- se tutti i test passano, il mutante **sopravvive**: c'è un comportamento che nessun test verifica.
 
## Configurazione (`pom.xml`)
- **PiTest 1.30.2** + **pitest-junit5-plugin 1.2.3**
- `targetClasses` / `targetTests`: `service.impl.*` e `validation.*`, gli stessi package del gate JaCoCo. Resta fuori `contextLoads`, che richiede il database.
- Mutatori: set predefinito (`DEFAULTS`)
- **Quality gate**: `mutationThreshold` 80, `coverageThreshold` 80
- `threads` 4, `timeoutConstant` 5000, `timeoutFactor` 1.5 (per i mutanti che generano cicli infiniti)
- Report HTML + XML in `target/pit-reports/`
 
Comando locale:
```
./mvnw test-compile org.pitest:pitest-maven:mutationCoverage
```
 
## Workflow separato (`mutation.yml`)
PiTest esegue i test una volta per ogni mutante, quindi è molto più lento della CI normale. Per questo ha un workflow a parte:
- si avvia **a mano** (`workflow_dispatch`) oppure con un push su `main` che modifica `src/**` o `pom.xml`. Un commit che cambia solo la documentazione non lo avvia;
- non usa MySQL, perché i test sono unitari con mock;
- `permissions: contents: read` (minimo privilegio);
- il report viene salvato come artifact per 14 giorni;
- fallisce se la mutation score scende sotto l'80%.
 
## Risultati
 
| | Prima | Dopo |
|---|---|---|
| Mutanti generati | 171 | 171 |
| Uccisi | 160 | **169** |
| Sopravvissuti | 9 | **0** |
| Senza copertura | 2 | 2 |
| **Mutation score** | 94% | **99%** |
| **Test strength** | 95% | **100%** |
 
La *test strength* considera solo i mutanti su righe coperte: al 100% significa che ogni mutante su codice eseguito dai test viene ucciso.
 
## Analisi dei 9 sopravvissuti
Nessuno era equivalente: ogni mutazione cambiava davvero il comportamento. Seguivano 3 schemi:
 
1. **Effetto mai controllato** (4 mutanti). Il test chiamava il metodo ma non verificava il risultato.
   - #3, #4, #5 (`NullReturnVals`): `updateHotelByManagerId`, `resetPassword` e `saveUser` restituivano `null` e i test passavano, perché nessuno controllava il valore restituito.
   - #2 (`VoidMethodCall`): rimossa `setAddress` in `updateHotelByManagerId`, ma nessun test controllava l'indirizzo dopo l'aggiornamento.
   - *Correzione*: asserzioni sul valore restituito e sui campi aggiornati.
2. **Dati di test uguali al risultato atteso** (4 mutanti, `VoidMethodCall`). L'input era già nella forma finale, quindi togliere l'istruzione non cambiava nulla.
   - #1: `updateHotel` senza `setName`, ma il nuovo nome era uguale al vecchio ("Hotel Test").
   - #6, #7: `setFormattedDataToUser` senza `setName`/`setLastName`, ma l'utente si chiamava già "Mario Rossi".
   - #9: `setFormattedDataToAddress` senza `setCountry`, ma " italy" formattato coincideva con il vecchio "Italy".
   - *Correzione*: valori nuovi diversi da quelli esistenti (es. "france").
3. **Dati non abbastanza discriminanti** (1 mutante, #8, `BooleanTrueReturnVals`). In `HotelSearchServiceImpl` il filtro delle camere singole sostituito con `true` non cambiava il risultato, perché nei test le singole avevano sempre più disponibilità delle doppie. *Correzione*: un caso con singole 1 e doppie 3.
 
Il #9 riguardava un test che aveva superato anche la revisione manuale: il mutation testing serve anche a controllare chi scrive i test.
 
## I 2 mutanti senza copertura
- **`catch` di `CardExpiryValidator`**: blocco irraggiungibile, perché la regex controlla già il formato (mese 01–12, anno di due cifre) prima del parsing. È un mutante **equivalente**: nessun test può distinguerlo dall'originale.
- **`RoomServiceImpl.findRoomsByHotelId`**: restituisce `null`, non è implementato e non è usato. Non è testato di proposito: un test confermerebbe un comportamento sbagliato.
 
## Conclusione
Copertura alta e test efficaci non sono la stessa cosa. JaCoCo indicava il 99,6% di righe, ma 9 errori introdotti apposta non venivano rilevati. Dopo le correzioni ogni mutante su codice coperto viene ucciso. Dettagli sulla copertura in [coverage.md](coverage.md).
 