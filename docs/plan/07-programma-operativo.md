# 07. Programma operativo: a breve, medio e lungo termine

> **Stato:** scritto il 23 novembre 2026; il checkpoint operativo corrente è mantenuto in [08-stato-e-continuazione.md](08-stato-e-continuazione.md). La [roadmap](06-roadmap-rischi-backlog.md) (sezione 8) descrive il prodotto e il backlog; questo programma definisce file, criteri di accettazione e dipendenze. Le decisioni ordinarie sono delegate all’implementatore: restano soltanto vincoli reali di hardware, credenziali e permessi.
>
> Ogni voce ha una issue su GitHub, nella milestone del suo periodo (sezione 9). Quando un batch è fatto, questo documento, la roadmap e le issue si aggiornano nei commit diretti su `main` (sezione 11). **Dove siamo adesso: la [sezione 0](#0-stato-delle-voci).** Le sezioni 2 e 3 descrivono lo stato di partenza del 23 novembre e restano come storia.

## 0. Stato delle voci

Aggiornato al 2 gennaio 2027. Una voce fatta ha la nota "Fatto" sotto la sua descrizione, con ciò che differisce dal
progetto; la sua issue è chiusa. Questa tabella si aggiorna in ogni batch su `main` (sezione 11).

| Voce | Che cosa | Stato | PR / commit | Issue |
|---|---|---|---|---|
| B1.1 | Baseline di detekt a zero | **in corso**: baseline 21 (12 complessità, 8 annidamenti, 1 ciclo); la firma `SoundBoard.mixLoop` è stata rimossa dopo il report non filtrato Android #737, senza nuove fingerprint | #258, #265, #268, #271, #293, #700, #703, #705, #713, #715, #717, #722, #728, #731, #733, #735, #737; commit `d2af3c2` | #224 aperta |
| B1.2 | Spec 15 e ADR 0014 | fatta | #258 | #225 |
| B1.3 | Licenze in CI | fatta | #258 | #226 |
| B1.4 | Matrice di parità | fatta | #258 | #227 |
| B1.5 | Copie dei salvataggi e migrazioni | fatta | #258 | #228 |
| B1.6 | Lista di rilascio | fatta | #258 | #229 |
| B2.1 | Il tempo che cambia i prezzi | fatta | #258 | #230 |
| B3.1 | Viaggiatori che camminano | fatta | #264 | #231 |
| B3.2 | Paesani alla festa | fatta | #260 | #232 |
| B4.1 | Missioni a tempo e prove delle stagioni | fatta | #259 | #233 |
| G1 | Decisioni operative delegate (sezione 8) | **risolta come delega permanente**: tutte le decisioni di progetto sono assunte dall'implementatore; le scelte operative sono registrate nella sezione 8 e non costituiscono gate di approvazione | commit di riallineamento autonomia | #234 chiusa |
| C1.1 | Stanze del cottage | fatta | #266 | #235 |
| C1.2 | Affissi scelti | fatta | #265 | #236 |
| C2.1 | Compagni scelti (il gruppo) | fatta | #267 | #237 |
| C3.1 | Dungeon di Gideon, forma ridotta | fatta | #268 (spec), #269 | #238 |
| C4.1 | Streaming con thread | **fatta** | batch 14 | #239 chiusa |
| C4.2 | Misure e pipeline prestazioni Android/desktop | **fatta (accettazione tecnica)**: test JVM e budget, pipeline di prefetch/raster/upload asincroni, texture gestite, prove nightly API 30/34 e ThreadSanitizer verificati; nightly #51 (1 gennaio, SHA `4368b21`) verde. Registrati in `docs/design/performance.md` due trace reali Android del 2 gennaio: portrait 1280×2772/high (55 finestre, 115/121/122 FPS min/mediana/max) e landscape 2772×1280/normal (58 finestre, 110/120.5/122 FPS); al massimo un frame oltre 33 ms per finestra, zero job texture falliti. La qualità alta mostra job raster CPU fino a 8.76 s e 48 richieste respinte per il limite di coda a otto; normal fino a 2.19 s e 26 richieste respinte. Sono lavori in background, non tempi di upload o frame. I log non identificano Fenwick/villaggio/combattimento: le tre misure per scena restano un gate della checklist pre-release, non un difetto aperto della pipeline | batch 13-15, diagnostica e trace 2 gennaio 2027 | #240 chiusa |
| C4.3 | Tutorial Android senza sovrapposizioni | **fatta**: safe lane responsive, esclusione sagoma, card che si restringe o cede spazio, geometrie portrait/landscape e CI verdi; il proprietario conferma il 2 gennaio 2027 che non restano problemi di interfaccia sul dispositivo | commit `34b86ca`, regressioni e conferma del proprietario | #300 chiusa |
| C5.1 | Una settimana di gioco | fatta | #264 | #241 |
| C6.1 | Sintetizzatore / identità sonora | **differita, non bloccata**: musica e ambience restano spente; l'implementatore decide autonomamente se e quando sviluppare una nuova palette, senza riattivare il vecchio mix | decisione operativa nella sezione 8 | #242 aperta |
| D1-D4 | Storie laterali degli otto protagonisti | fatte | #261, #262, #263 | #243-#246 |
| E1.1 | Modalità qualità | **fatta** | batch 13 | #247 chiusa |
| E1.2 | Log dei crash | fatta | #265 | #248 |
| E1.3 | Traduzioni e accessibilità | fatta | #268 | #249 |
| E2.1 | Rimappatura su Android | **fatta** | batch 14 | #250 chiusa |
| E2.2 | Controller su Android | **fatta** | batch 13 | #251 chiusa |
| E3.1 | Pipeline di rilascio | **fatta**; test in bozza, tag e passaggio a release pubblica sono gestiti dall'implementatore quando i gate sono soddisfatti | batch 13 | #252 chiusa |
| E3.2 | Firma del codice | **in preparazione**: strategia tecnica definita; resta la disponibilità effettiva di SignPath e dei segreti di firma CI, senza approvazione del proprietario | pipeline release e documentazione | #253 aperta |
| E4.1 | Documentazione per i mod | fatta | #263 | #254 |
| E4.2 | Pagina di download | **aperta, scelta tecnica già presa**: GitHub Pages come sito canonico, GitHub Releases per i pacchetti, itch.io secondario | `docs/` e workflow Pages | #255 aperta |
| F1 | Dopo la 1.0 | **aperta** (lungo termine) | | #256 aperta |

**Prossime attività, nell’ordine operativo:** (1) proseguire B1.1 con pochi rilievi per batch, senza sacrificare il lavoro di prodotto; (2) eseguire il dry-run E3.1 e verificare davvero pacchetti, checksum e SBOM; (3) realizzare e provare il sito GitHub Pages E4.2; (4) completare E3.2 quando il provider e i segreti di firma sono tecnicamente disponibili; (5) mantenere come gate pre-release le misure Android separate in Fenwick, villaggio e combattimento. C4.3 è chiusa. Nessuna voce attende una decisione ordinaria del proprietario: si sospende soltanto l’operazione che dipende materialmente da hardware, credenziali o permessi non disponibili.

## 1. Come leggere questo programma

- **Batch**: un insieme ampio di voci correlate, sviluppato e committato direttamente su `main`. Per il progetto esiste un solo ramo; non si creano rami temporanei e non si aprono PR ordinarie. Le issue si aggiornano esplicitamente quando i criteri di accettazione sono verificati.
- **Voce**: un pezzo di lavoro con un ID (B1.1, C2.1, D1...), una taglia e criteri di accettazione. Ogni voce ha la sua issue, con lo stesso ID nel titolo.
- **Taglie**: relative, non di calendario (come nella roadmap). S piccola, M media, L grande, XL più batch.
- **Fatta**: una voce è fatta quando rispetta la *Definition of Done* di `CLAUDE.md`, i suoi criteri di accettazione qui sotto, e la CI è verde su Windows, Linux e Android.
- **Bloccata**: la voce dipende da un vincolo tecnico, hardware, di credenziali o permessi non disponibile. La delega decisionale non costituisce un gate; tutte le attività indipendenti proseguono.
- Ogni voce descrive: **Cosa**, **Perché**, **Come** (il progetto di massima), **File** (da elencare prima di iniziare, come chiede `CLAUDE.md`), **Accettazione**, **Rischi**, **Dipende da**.

## 2. Stato di partenza (verificato il 23 novembre 2026)

| Che cosa | Stato | Come lo si è verificato |
|---|---|---|
| Repository | `main` a `ecd4a4d` (PR [progliodario/aethermoor#223](https://github.com/progliodario/aethermoor/pull/223)); albero pulito; nessuna PR aperta; nessun tag; nessuna release; sul server solo il ramo `main` | `git status`, `gh pr list`, `git ls-remote` |
| Issue | nessuna aperta; una chiusa ([progliodario/aethermoor#181](https://github.com/progliodario/aethermoor/issues/181)). Le voci del programma sono state aperte in questo batch | `gh issue list` |
| CI su `main` | verde: `ci-data` (51 s) sull'ultimo merge; `ci-desktop` e `ci-android` verdi sul merge di [progliodario/aethermoor#222](https://github.com/progliodario/aethermoor/pull/222) e sulla PR [progliodario/aethermoor#223](https://github.com/progliodario/aethermoor/pull/223) | `gh run list` |
| Dati | `validate_data.py` OK (un pacchetto) | Python 3.13 del `.venv` |
| Strumenti | 73 test passati | `pytest -q tools/tests` |
| Documenti generati | `make_facts --check` e `gen_conformance --check` OK (30 file di vettori); catalogo, bilanciamento (0 valori anomali) e traduzioni (0 testi da guardare) rigenerati senza differenze | eseguiti in locale |
| Codice | circa 21 mila righe C++ (desktop, test inclusi) e circa 16 mila righe Kotlin (Android). Non compilato qui: il compilatore è la CI | `wc -l` |
| Debito Kotlin | baseline di detekt: 104 voci (96 dopo il primo batch, 90 dopo il terzo) | `android/config/detekt-baseline.xml` |
| GitHub (snapshot dell'audit iniziale, 23 novembre 2026) | protezione del ramo `main` assente; alert di vulnerabilità e aggiornamenti di sicurezza di Dependabot disattivati; wiki attiva; Discussions disattivate; merge commit e rebase consentiti oltre allo squash; secret scanning e push protection attivi | `gh api repos/progliodario/aethermoor`; ricontrollare live prima di cambiare impostazioni |
| Label | cinque label presenti su GitHub mancavano in `.github/labels.json` | confronto con `gh label list` |

## 3. Batch B0: ordine del repository (questo batch)

Questo batch porta il documento e sistema quello che i documenti dicevano e non era più vero. Ogni riga è una correzione fatta in questa PR.

| # | Dove | Che cosa non andava | Correzione |
|---|---|---|---|
| 1 | `docs/plan/02` (stato) | diceva che le specifiche 10, 11, 14 e 15 "devono ancora nascere" | aggiornato: 10, 11, 14, 16, 17 e 18 sono scritte; manca la 15 (B1.2) |
| 2 | `docs/plan/03` (stato) | diceva che nel gioco c'è un solo protagonista (Ren) | aggiornato: otto protagonisti, compagni, reincarnazione, titoli, tag, base |
| 3 | `docs/plan/04` (stato) | diceva "nessun suono" e "luci puntiformi non ancora" | aggiornato: 174 effetti sonori; le luci sono in `data/base/lights.json` |
| 4 | `docs/plan/05` (tabella di stato) | "23 file di vettori" (sono 30); citava la lista di rilascio come se esistesse; diceva che la wiki "il piano la voleva spenta" | aggiornato; la lista di rilascio è in B1.6; la wiki è in G1 |
| 5 | `docs/plan/README.md` | stato "al 13 novembre"; indice senza il documento 07; domande aperte già risposte (repository e identificativo Android) | aggiornati |
| 6 | `docs/plan/06`, rischio R1 | "23 suite di vettori" | 30 file |
| 7 | `docs/plan/06`, sezione 8.4, voce 1 | "quasi tutte funzioni lunghe" | 72 su 104 sono complessità ciclomatica: i numeri esatti sono in B1.1 |
| 8 | `docs/plan/01`, `desktop/README.md`, `THIRD_PARTY_NOTICES.md` | dicevano che il testo del desktop usa il font di debug di SDL | il desktop disegna con il font del pacchetto (spec 13); il font di debug è solo il ripiego |
| 9 | `README.md` e `README.en.md`, "Che cosa manca" | l'elenco non coincideva con la roadmap (i carri che viaggiano erano nel medio termine) | allineato alla sezione 8.4, con il rimando a questo documento |
| 10 | `.github/ISSUE_TEMPLATE/config.yml` | link alle Discussions, che sono disattivate: un link rotto per chi apre una domanda | sostituito con i link alla documentazione per i mod e a `CONTRIBUTING.md` |
| 11 | `.github/labels.json` | cinque label presenti su GitHub mancavano nel file sorgente (`accessibility`, `dependencies`, `github_actions`, `python`, `java`) | aggiunte; aggiunta anche `owner-decision` |
| 12 | `docs/adr/0008` | "accepted", ma le schermate sono scritte nel codice dei client | nota di stato; la decisione è in ADR 0014 (B1.2) |
| 13 | `docs/spec/README.md` | la spec 15 mancante non aveva un rimando al piano | rimando a B1.2 |
| 14 | `.github/workflows/release.yml` | il commento diceva "Skeleton (M0)" e che le build arrivano con i milestone | corretto: le build di prova esistono già in CI; la pipeline di rilascio è E3.1 |
| 15 | GitHub, issue e milestone | la roadmap (sezione 7) prometteva una issue per voce, ma non ne esisteva nessuna | create 33 issue (numeri 224-256) e 5 milestone, sezione 9 |
| 16 | tag `v0.0.1` | previsto da M0 e mai creato | non è un errore: viene creato dall’implementatore quando la checklist di release è qualificata |
| 17 | `CHANGELOG.md` | la modifica non c'era | voce nella sezione `Documentation` |
| 18 | `CLAUDE.md`, "Where things stand" | non diceva dove sta il programma | la riga "What comes next" rimanda a questo documento |
| 19 | `docs/index.md` | il documento 07 non era indicizzato | riga aggiunta, con il rimando "What comes next" |

## 4. Principi che valgono in ogni batch

1. **Spec prima.** Una regola nuova si scrive in `docs/spec/`, poi nel riferimento Python (`tools/reference/`), poi nei vettori di conformità, poi nei due client, dati e testi (IT ed EN) nello stesso batch.
2. **Un comportamento su due client.** Se un client resta indietro, si apre una issue `parity-debt` e si usa un gate di funzionalità (ADR 0009). Oggi il gate non è usato: lo si usa solo quando serve davvero.
3. **Mai modificare a mano i file generati** (lista in `CLAUDE.md`): si cambia la sorgente e si rigenera.
4. **Salvataggi.** Prima il banco di prova delle migrazioni (B1.5), poi il cambiamento; la copia della versione precedente resta nel repository.
5. **Combattimenti facili.** `balance_report` deve restare a zero valori anomali. Non si alza mai la difficoltà per bilanciare (`CLAUDE.md`, "Fights must be too easy").
6. **Identità sonora autonoma, riproduzione prudente.** Musica e ambience restano spente per impostazione predefinita perché il vecchio risultato non era soddisfacente; l'implementatore decide e sviluppa l'eventuale nuova direzione sonora, senza riattivare automaticamente il vecchio mix.
7. **Niente compilatore qui.** C++ e Kotlin si scrivono con cura e si verificano in CI. Si fanno passi piccoli, un file alla volta, con i conteggi dei test aggiornati nello stesso commit dei dati.
8. **Verifica autonoma.** L'implementatore esegue CI, test, analisi dei log e ispezione degli artefatti. Le prove manuali del proprietario sono feedback facoltativo, non un prerequisito per avanzare; non si dichiarano mai verificati FPS, resa visiva o giocabilità su hardware se non misurati.
9. **Un batch = modifiche e commit diretti su `main`**, con CI verde. CHANGELOG in inglese; le voci fatte passano da 06 §8.4 a 06 §8.3 in italiano; le issue si aggiornano esplicitamente dopo aver verificato i criteri di accettazione. Non si creano rami temporanei e non si aprono PR ordinarie.
10. **Nessun gate decisionale del proprietario.** La sezione 8 contiene scelte assunte dall'implementatore. Ci si ferma soltanto davanti a un vincolo tecnico, legale o di accesso non aggirabile in sicurezza; il resto del batch prosegue.

## 5. Le voci

Ogni periodo ha una milestone su GitHub (sezione 9). L'ordine dentro un periodo è quello di esecuzione.

### 5.1 A breve (B1-B4)

**Obiettivo:** ridurre il debito e il rischio prima dei cambiamenti grandi, e rendere visibile il mondo che c'è già. Sono i prossimi batch.

#### B1 Fondamenta (un batch, sei voci)

Batch unico con le voci B1.1-B1.6, più il lavoro di G1 che serve a sbloccare le decisioni. Il detekt (B1.1) è una voce lunga che continua nei batch successivi.

> **Stato (23 novembre 2026, primo batch del programma, con B2.1).** Fatte B1.2, B1.3, B1.4, B1.5 e B1.6, con i loro criteri di
> accettazione; B1.1 è avviata (baseline da 104 a 96: le due eccezioni ingoiate, le due voci inutilizzate, una funzione complessa e tre cicli con troppe
> uscite) e continua nei batch successivi. Differenze dal progetto: la copia dei salvataggi di B1.5 contiene anche un salvataggio del
> mondo generato con tutti i campi che solo i client scrivono, letto e riscritto dai due client; le licenze di B1.3 contano anche gli
> strumenti scaricati dalla CI (ktlint, detekt).

##### B1.1 Detekt
- **Cosa:** portare la baseline da 104 voci a zero (`android/config/detekt-baseline.xml`): 72 `CyclomaticComplexMethod`, 19 `NestedBlockDepth`, 9 `LoopWithTooManyJumpStatements`, 2 `SwallowedException`, 1 `UnusedPrivateProperty`, 1 `UnusedParameter`.
- **Perché:** la baseline è debito che cresce con ogni funzione nuova, e le eccezioni ingoiate nascondono errori veri.
- **Come:** prima le due `SwallowedException` (l'errore si registra o si rilancia), poi le due voci inutilizzate, poi le uscite dai cicli e l'annidamento (si estraggono funzioni), infine la complessità file per file, partendo dal file con più voci. Un commit per file, che toglie le sue voci dalla baseline. Mai aggiungere voci. A zero, il file si cancella e `docs/dev/kotlin-style.md` lo dice.
- **File:** `android/config/detekt-baseline.xml`, `android/core/src/main/kotlin/**`, `android/game/src/main/kotlin/**`, `docs/dev/kotlin-style.md`.
- **Accettazione:** `kotlin-style` verde; la baseline ha meno voci a ogni batch, con conteggio e SHA registrati in questo programma e nella issue #224; a zero il file è cancellato.
- **Rischi:** senza compilatore locale ogni estrazione può rompere la build. Si fa un file alla volta. I test JVM (`:core:test`) coprono la logica del simulatore; il modulo `game` non ha test, quindi lì si fanno solo estrazioni meccaniche.
- **Taglia:** L, su più batch. **Dipende da:** niente. Issue: [progliodario/aethermoor#224](https://github.com/progliodario/aethermoor/issues/224).
- **Fatto in parte (28 dicembre 2026, PR #293).** In `World.kt` la logica di selezione del bersaglio e di risoluzione dei drop è stata estratta da
  `doHits` e `onKill`; il flusso casuale e l'ordine degli effetti restano invariati. La baseline scende da 73 a 69 segnalazioni: 52
  di complessità ciclomatica, 16 di annidamento e una di uscite dai cicli.
- **Fatto in parte (29 dicembre 2026, commit diretti su `main`).** In `World.kt` sono state estratte la ricerca della creatura addomesticabile, la risoluzione dell'attacco ad area, la preparazione degli
  ingredienti/risultato della creazione e le fasi di movimento, selezione del bersaglio e attacco del compagno e dell'amico addomesticato. Il calcolo delle statistiche derivate separa ora i moltiplicatori dei talenti dai bonus piatti dell'equipaggiamento, mantenendo gli ordini stabiliti. La gestione dei colpi ricevuti separa parata/contrattacco, rinascita e applicazione degli effetti elementali, senza cambiare i tiri casuali né la sequenza degli eventi. La selezione del bersaglio del fulmine e la risoluzione del colpo sono state isolate, mantenendo la precedenza in caso di pari distanza.
  Ordine dei nemici, priorità del bersaglio marcato, cooldown, cura, consumi e tiri di qualità restano invariati. La baseline scende da
  68 a 63 segnalazioni: 46 di complessità ciclomatica, 16 di annidamento e una di uscite dai cicli.

- **Fatto in parte (30 dicembre 2026, commit diretto su `main`).** In `AethermoorGame.kt` la ricerca della destinazione di una missione separa ora la risoluzione delle persone, i bersagli delle creature, le tane, i villaggi e le risorse raccoglibili. L'ordine delle priorità e dei risultati resta invariato; la baseline scende da 60 a 58 segnalazioni: 42 di complessità ciclomatica, 15 di annidamento e una di uscite dai cicli.

- **Fatto in parte (30 dicembre 2026, commit diretto su `main`).** In `AethermoorGame.kt` la composizione del diario è stata separata in sezioni indipendenti per stato, missioni, compagno, abitudini, titoli e bestiario. Il contenuto e l'ordine delle righe restano invariati; la baseline scende da 58 a 56 segnalazioni: 41 di complessità ciclomatica, 14 di annidamento e una di uscite dai cicli.

- **Fatto in parte (30 dicembre 2026, commit diretto su `main`).** In `AethermoorGame.kt` il rendering del diario, della minimappa e dell’analizzatore è stato suddiviso in helper per righe/opzioni, campionamento/indicatori e selezione/testo/sfondo. Ordine di disegno, testi, visibilità, obiettivi e conteggio dei fotogrammi restano invariati. La baseline scende da 56 a 53 segnalazioni: 38 di complessità ciclomatica, 14 di annidamento e una di uscite dai cicli.

- **Fatto in parte (30 dicembre 2026, commit diretto su `main`).** In `AethermoorGame.kt` il tracker delle missioni attive, le righe degli obiettivi, il calcolo del layout e il rendering del dialogo e la scelta dell’etichetta d’interazione sono separati in helper. Ordine di disegno, condizioni e testi restano invariati. La baseline scende da 53 a 52 segnalazioni: 37 di complessità ciclomatica, 14 di annidamento e una di uscite dai cicli.
- **Fatto in parte (30 dicembre 2026, commit diretto su `main`).** La schermata iniziale Android separa ora geometria e hit box, sfondi degli slot, etichette delle azioni e riepilogo del profilo. Le aree cliccabili, l'ordine di disegno e le azioni disponibili restano invariati. La baseline scende da 52 a 51 segnalazioni: 36 di complessità ciclomatica, 14 di annidamento e una di uscite dai cicli.
- **Fatto in parte (31 dicembre 2026, commit diretto su `main`).** In `World.kt` la gestione degli oggetti consumabili separa ora il dispatch dagli effetti, dal tiro deterministico del dono di Yuki e dal ripristino di vita/mana. L'ordine di applicazione, i contatori, il consumo e il tiro casuale restano invariati. Il report Detekt non filtrato della CI Android run `53010364943` conferma che la firma `useItem` non è più presente; rimossa la sola voce verificata, la baseline scende da 39 a 38 (24 complessità, 13 annidamenti, un ciclo).
- **Fatto in parte (1 gennaio 2027, commit diretto su `main`).** Il report Detekt non filtrato dell'artefatto `kotlin-style` della CI Android run #695 (`53091006913`, commit `7e4d97f`) conferma che le firme `drawOverlays` in `AethermoorGame.kt` e `coverage` in `Raster.kt` non sono più presenti. Rimosse soltanto queste due voci obsolete; la baseline passa da 38 a 36 (23 complessità, 12 annidamenti, un ciclo), senza nuove fingerprint nel report.
- **Fatto in parte (1 gennaio 2027, commit diretto su `main`).** In `ConformanceAudioDirectorTest.kt`, `profileSuite` delega ora le asserzioni su imprese/doni a `assertProfileDeeds`, mantenendo gli stessi valori attesi e l'ordine delle verifiche. L'artefatto Detekt non filtrato della CI Android #700 sul commit `b0350e17e494231f8fc98120b2cfebe69ad90260` non contiene più la fingerprint `profileSuite`; rimosso soltanto quel fingerprint, la baseline passa da 36 a 35 (22 complessità, 12 annidamenti, un ciclo). Le 49 righe del report corrispondono a 35 fingerprint uniche, tutte coperte dalla baseline precedente meno la firma obsoleta; nessuna nuova fingerprint.
- **Fatto in parte (1 gennaio 2027, commit diretto su `main`).** In `WorldGenTest.kt`, `chunkWindowSuite` ora delega il modello di streaming a `SpawnerWindow`, che conserva ordine di generazione, tick di morte/respawn, filtro della finestra e digest dei nemici. Il report Detekt non filtrato dell'artefatto `kotlin-style` Android #703 sul commit `a71d1d0363be6b709fac02358519f90edb750174` contiene 47 righe diagnostiche ma 33 fingerprint uniche: le sole fingerprint presenti nel baseline ma assenti dal report sono `CyclomaticComplexMethod` e `NestedBlockDepth` della funzione `chunkWindowSuite`; nessuna fingerprint nuova. Rimosse soltanto queste due voci, la baseline passa da 35 a 33 (21 complessità, 11 annidamenti, un ciclo).
- **Fatto in parte (1 gennaio 2027, commit diretto su `main`).** In `WorldGenTest.kt`, le asserzioni di `guildSuite` sono separate in helper per rank, singola offerta, iterazione per insediamento e aggregazione. Il report Detekt non filtrato Android #705 sul commit `7be5c40cff4593c855b8db040de85c6019beb86a` mostra 46 righe e 31 fingerprint uniche, senza la precedente `NestedBlockDepth` di `guildSuite` e senza nuove fingerprint. Rimosso soltanto quel fingerprint, la baseline scende a 32 (21 complessità, 10 annidamenti, un ciclo).
- **Fatto in parte (2 gennaio 2027, commit diretti su `main`).** In `ChunkStore.kt`, `forEachPropIn` delega il filtro a un helper inline per singolo chunk; limiti inclusivi, ordine dei chunk, ordine delle props e callback restano invariati. `WorldGenTest.streamedPropRectangleKeepsChunkAndPropOrder` confronta la vista streamed del villaggio con una scansione indipendente dei quattro chunk caricati. Il report non filtrato Android #713 sul commit `daa6ee3` non contiene più la fingerprint `NestedBlockDepth` di `ChunkStore.forEachPropIn` e non segnala nuove fingerprint; rimossa la sola voce obsoleta, la baseline scende da 32 a 31 (21 complessità, 9 annidamenti, un ciclo).

##- **Fatto in parte (2 gennaio 2027, commit `f751863` e seguito).** In `ScenarioSupport.kt`, `assertCheckpoint` è stato suddiviso in verifiche focalizzate per giocatore/nemici, talenti, contenitori, statistiche, compagni, bestiario, equipaggiamento e storia. L’ordine delle asserzioni, i valori attesi e i messaggi diagnostici sono invariati. Il report Detekt non filtrato di Android CI #715 conferma l’assenza della vecchia fingerprint e nessun nuovo rilievo; `:core:test` e la generazione dell’APK sono passati. La stessa esecuzione ha evidenziato una riga vuota mancante, corretta nel commit successivo insieme alla rimozione verificata dal baseline. La baseline scende a 30 (20 complessità, 9 annidamenti, 1 ciclo).
- **Fatto in parte (2 gennaio 2027, commit `d2afc9e` e seguito).** In `WorldGen.kt`, `naturalBiomeAt` delega ora la sola classificazione climatica a `naturalClimateBiome`; `Sites.compute` separa la ricerca invariante di casa/landmark dalla generazione casuale delle sedi. Il report Detekt non filtrato di Android CI #717 conferma che entrambe le vecchie fingerprint sono assenti e che nessun helper estratto genera nuove segnalazioni. Hash, ordine delle estrazioni, formule, verifiche e precedenze sono rimasti invariati. Android CI #717 ha segnalato una riga vuota superflua prima della graffa della classe `Sites`; il primo intervento di sola formattazione ha rimosso per errore anche la graffa di chiusura, problema rilevato da Android CI #718 come file Kotlin non valido. La graffa viene ripristinata in questo follow-up; la baseline è a 28 (18 complessità, 9 annidamenti, 1 ciclo), in attesa della nuova matrice esatta.
- **Fatto in parte (2 gennaio 2027, commit `50c459a` e seguiti).** Il test `theOverworldIsStreamedFromTheContentPackAndIsPlayable` è stato suddiviso in creazione fixture e verifiche separate per spawn, finestra di streaming, dialogo dell'anziano, negozio, gilda, Pietre di Soglia, routine e round-trip del salvataggio. La simulazione resta unica e condivisa; seed, ordine delle interazioni e asserzioni sono rimasti invariati. Il report non filtrato #720 conferma l'assenza delle due firme originali, ma evidenzia un annidamento residuo in `findSettlementStone`; la ricerca è stata separata in helper per riga, chunk e prop mantenendo l'ordine `cy → cx → props`. Il report non filtrato #722 conferma che anche questo helper è privo di rilievi e che non sono state introdotte nuove fingerprint. Le tre correzioni ktlint sono state applicate nel commit `4e4003f`; la baseline passa da 28 a 26 (17 complessità, 8 annidamenti, 1 ciclo).
- **Fatto in parte (2 gennaio 2027, commit `a26780f` e seguiti).** `scenarioFromJson` è stato suddiviso in parser mirati per mappa, setup del giocatore/abilità, titoli, gift, nemici, talenti, ricette, farming, gather nodes, item ed equipaggiamento, shops e setup meteo/combat. Il test aggiuntivo verifica direttamente pane, effetto curativo, letto, furniture spot e assenza di stazioni temper/reforge. Il primo run ha rivelato che i blocchi di stazione assenti venivano convertiti in `""` invece di `null`, alterando il comportamento degli item; il parser ora conserva la nullabilità originale. Android CI #728 passa integralmente: test JVM/conformance, test prestazionale, APK debug, ktlint e Detekt. Il report Detekt non filtrato #728 conferma che la firma originale `scenarioFromJson` è assente e che nessun helper estratto genera nuove segnalazioni; la baseline passa da 26 a 25 (16 complessità, 8 annidamenti, 1 ciclo).
- **Fatto in parte (2 gennaio 2027, commit `5493b48`).** In `World.kt`, il ramo `EnemyState.ATTACK` di `WorldSim.behaveEnemy` è stato estratto in `updateEnemyAttack`. Rimangono invariati l'incremento `stateTick`, la finestra esatta del colpo, la distanza, il controllo `iframes`, la possibilità che una riposta uccida il nemico e il ritorno a `CHASE` solo se vivo dopo il recupero. I vettori combat verificano chase/attacco/danno, dodge e iframe, riposta e ritorno oltre il leash. Android CI #731 passa integralmente e il report Detekt non filtrato conferma l'assenza della vecchia firma e nessun rilievo nuovo nel helper; la baseline scende da 25 a 24 (15 complessità, 8 annidamenti, 1 ciclo).
- **Fatto in parte (2 gennaio 2027, commit `e19a599` e seguito).** In `Raster.kt`, `rasterize` delega ora il rendering di una singola layer a `rasterizeLayer` e la conversione RGBA a `rgbaBytes`. La palette di variante, l'accumulatore e la mask restano condivisi; l'ordine delle layer, fill prima dello stroke, geometria, blur, compositing, divisione per alpha e arrotondamento dei canali sono invariati. Android CI #733 passa con JVM/conformance, test prestazionale, APK, ktlint e Detekt; il report non filtrato non mostra la vecchia firma né nuovi rilievi nei helper. CI dati #728 passa sui vettori e sui controlli di parità; desktop CI #715 è ancora in esecuzione sul medesimo SHA. La baseline scende da 24 a 23 (14 complessità, 8 annidamenti, 1 ciclo).
- **Fatto in parte (2 gennaio 2027, commit `9ca4fac`).** In `Music.kt`, `MusicDirector.update` delega ora la registrazione dei cue a `rememberCue` e la composizione dei layer a `layersFor`. L'ordine dei cue, l'esclusione `gather`/`craft`, le soglie temporali fight/boss, la gestione del cue `die` e l'ordine `base → tension → combat → boss` sono invariati. Android CI #735 passa con ktlint, Detekt, suite JVM/conformance, test prestazionale e APK debug; il report non filtrato conferma che la vecchia firma e i due helper non producono rilievi. CI dati #730 passa sui vettori `music_director`. Musica e ambience restano disattivate per default. La baseline scende da 23 a 22 (13 complessità, 8 annidamenti, 1 ciclo).
### B1.2 Spec 15 e ADR 0014
- **Cosa:** scrivere `docs/spec/15-ui-layout.md`, cioè le regole di layout che entrambi i client seguono (pannelli, margini, dimensioni del testo, i valori del tema "Finestra di sistema"). E l'ADR 0014: le schermate restano nel codice di ogni client fino alla 1.0; la UI dichiarativa dell'ADR 0008 è rinviata. L'ADR 0008 riceve la nota di stato.
- **Perché:** la spec 15 è l'unico documento della serie che manca. Il tema "Finestra di sistema" del piano (M4) non esiste come tema dichiarato: il suo aspetto è nel codice dei due client.
- **Come:** la spec descrive ciò che i client fanno oggi (leggendo `desktop/src/app/main.cpp` e le schermate Kotlin), non ciò che il piano immaginava. Le costanti (colori, margini, dimensioni) della spec devono coincidere con il codice. `check_frames` difende l'aspetto del desktop.
- **File:** `docs/spec/15-ui-layout.md` (nuovo), `docs/spec/README.md`, `docs/adr/0014-*.md` (nuovo), `docs/adr/README.md`, `docs/adr/0008-*.md`, `CHANGELOG.md`.
- **Accettazione:** la spec 15 e l'ADR 0014 sono indicizzati; `pytest` (documenti) verde; l'ADR 0008 punta all'ADR 0014.
- **Rischi:** la UI dichiarativa resta rinviata fino all’1.0 secondo ADR 0014; si anticipa soltanto se l’implementatore rileva una necessità tecnica o di prodotto.
- **Taglia:** M. **Dipende da:** niente. Issue: [progliodario/aethermoor#225](https://github.com/progliodario/aethermoor/issues/225).

##### B1.3 Licenze in CI
- **Cosa:** `tools/licenses.py` e una tabella `tools/licenses.json` (una riga per dipendenza, da vcpkg, Gradle e pip, con la sua licenza). Il controllo fallisce se una dipendenza non ha una riga o se la sua licenza non è ammessa: MIT, BSD, Apache-2.0, zlib, BSL-1.0, OFL; EPL-2.0 solo nei test. Lo stesso strumento genera `THIRD_PARTY_NOTICES.md`.
- **Perché:** il rischio R10 del piano (licenze incompatibili con GPLv3) ha come mitigazione un controllo automatico in CI. Oggi il controllo non c'è, e `THIRD_PARTY_NOTICES.md` è scritto a mano: la sua frase "tools/licenses.py (planned)" è ancora vera.
- **File:** `tools/licenses.py`, `tools/licenses.json` (nuovi), `THIRD_PARTY_NOTICES.md`, `.github/workflows/ci-data.yml`, `tools/tests/`, `CLAUDE.md` (lista dei file generati).
- **Accettazione:** aggiungere una dipendenza senza riga fa fallire `ci-data`; un test in `tools/tests` lo verifica.
- **Taglia:** S-M. **Dipende da:** niente. Issue: [progliodario/aethermoor#226](https://github.com/progliodario/aethermoor/issues/226).

##### B1.4 Matrice di parità
- **Cosa:** `tools/make_parity.py` genera `docs/design/parity.md`: per ogni suite di `tests/conformance/`, il test di ciascun client che la esegue, letto dai sorgenti dei test. `--check` in `ci-data` fallisce se un client non esegue una suite.
- **Perché:** R1 (due motori che divergono) ha probabilità alta e impatto alto. Oggi la parità si regge sulle specifiche e sui vettori, ma nessun controllo verifica che entrambi i client eseguano tutte le suite. Il comando `/parity-check` non è in CI.
- **File:** `tools/make_parity.py`, `docs/design/parity.md` (generato), `.github/workflows/ci-data.yml`, `.claude/commands/parity-check.md`, `tools/tests/`, `docs/design/README.md`.
- **Accettazione:** la matrice è generata; togliere una suite da un client fa fallire `ci-data`; il comando `/parity-check` rimanda allo strumento.
- **Taglia:** M. **Dipende da:** niente. Issue: [progliodario/aethermoor#227](https://github.com/progliodario/aethermoor/issues/227).

##### B1.5 Migrazioni dei salvataggi
- **Cosa:** una copia del salvataggio di ogni versione in `tests/saves/`, scritta dal riferimento. Ciascun client e `pytest` la caricano e controllano lo stato. Un cambio del formato senza migrazione e senza la copia della versione precedente fa fallire la build.
- **Perché:** oggi c'è solo la versione 1. B4.1, C1.1, C1.2 e C2.1 cambiano il salvataggio. Il piano (R12) chiede migrazioni provate prima dei cambi.
- **Come:** la mappa dei campi è `SAVE_SPLITS` in `tools/conformance_m4.py`: un campo nuovo va registrato lì e ripristinato prima di ciò che lo legge (`CLAUDE.md`, "Pitfalls").
- **File:** `tests/saves/` (nuovo), `tools/reference/combat.py` (`save_state`, `load_state`), `tools/conformance_m4.py`, `desktop/tests/`, `android/core/src/test/`.
- **Accettazione:** la copia della versione 1 si carica nel riferimento, in C++ e in Kotlin; un campo nuovo senza copia fa fallire la build.
- **Taglia:** M. **Dipende da:** niente. Issue: [progliodario/aethermoor#228](https://github.com/progliodario/aethermoor/issues/228).

##### B1.6 Lista di rilascio
- **Cosa:** `docs/dev/release-checklist.md`: criteri verificabili per qualificare Alpha 0.1. CI verde sullo SHA esatto; artefatti scaricati e controllati; prove di avvio, salvataggio e ripresa sulle piattaforme accessibili; nessun gate di approvazione del proprietario. Il piano (documenti 05 e 06) la cita come esistente: da questo batch esiste davvero.
- **File:** `docs/dev/release-checklist.md` (nuovo), `docs/plan/05-*.md`, `docs/plan/06-*.md`.
- **Accettazione:** il file esiste ed è linkato; `pytest` (documenti) verde.
- **Taglia:** S. **Dipende da:** niente. Issue: [progliodario/aethermoor#229](https://github.com/progliodario/aethermoor/issues/229).

#### B2 Il tempo che cambia i prezzi (8.4, voce 2)

##### B2.1 Il tempo che cambia i prezzi

> **Fatta (23 novembre 2026).** Come progettato, con due scelte: anche il prezzo di vendita sale (il bottegaio paga di più ciò che la
> pioggia rende raro), e la neve è una regione con il suo rincaro (`region_rise_pm`, Frostveil). Le merci sono `time.weather.weather_goods`.
- **Cosa:** con la pioggia le merci di campagna (cibo, legna, erbe) costano il 10% in più nei negozi; con la neve il 20%. Il valore viene da una tabella nei dati e il prezzo non scende mai sotto quello base. Un suggerimento lo dice la prima volta che piove.
- **Perché:** il tempo c'è (pioggia, neve, nebbia, notte, vento, temporali, stagioni), ma non cambia l'economia. È la voce 2 di 8.4 e la più piccola che collega due sistemi già fatti.
- **Come:** la regola va in `docs/spec/06-items.md` (prezzi) e `docs/spec/08-world-time.md` (tempo). Il calcolo è nel riferimento (`tools/reference/combat.py`). Gli scenari nuovi (`combat_rain_prices`, `combat_snow_prices`) vanno in `tools/conformance_m3.py`, dove stanno gli scenari dei negozi (`combat_market_days`, `combat_renown_prices`).
- **File:** `docs/spec/06-items.md`, `docs/spec/08-world-time.md`, `tools/reference/combat.py`, `tools/conformance_m3.py`, `data/base/hints.json`, `data/base/i18n/it/`, `data/base/i18n/en/`, `desktop/src/sim/world.cpp`, `android/core/src/main/kotlin/io/github/progliodario/aethermoor/core/sim/World.kt`.
- **Accettazione:** i nuovi scenari passano in C++ e Kotlin; `balance_report` resta a zero valori anomali; i testi esistono in IT ed EN; `make_facts` è aggiornato.
- **Rischi:** il numero (10% e 20%) è una scelta di design nei dati; l’implementatore lo rivede autonomamente se i dati di gioco o il feedback raccolto ne dimostrano la necessità.
- **Taglia:** M. **Dipende da:** B1.4. Issue: [progliodario/aethermoor#230](https://github.com/progliodario/aethermoor/issues/230).

#### B3 Il mondo che si vede (8.4, voci 4 e 5)

##### B3.1 Viaggiatori che camminano
- **Cosa:** tra due fermate del percorso (`route`), il viaggiatore cammina sulla strada. La sua posizione si calcola dall'orologio del mondo, lungo un percorso di caselle di strada scritto nel `route` da `tools/make_caravan.py`. Non si salva nulla, e il viaggiatore non è mai solido.
- **Perché:** oggi Odo, Brannoc e Lark *compaiono* alla fermata del giorno (`docs/spec/07`, "Viaggiatori"). Il piano (M6) voleva carri che si vedono viaggiare.
- **Come:** il percorso è generato dallo strumento con una ricerca sulle caselle di strada con ordine fisso dei vicini, così i due client concordano. Scritto nei dati, non calcolato a runtime. La posizione è una funzione del tempo di mondo con aritmetica intera. Scenario `traveller_walks` a orari fissati, nel modulo dei viaggiatori (`tools/conformance_m4.py`, dove sta già `traveller_moves`).
- **File:** `docs/spec/07-quests-and-dialogue.md`, `docs/spec/09-worldgen.md`, `tools/make_caravan.py`, `tools/reference/worldtime.py`, `tools/conformance_m4.py`, `desktop/src/sim/world.cpp`, `desktop/src/sim/world_map.cpp`, `android/core/src/main/kotlin/io/github/progliodario/aethermoor/core/sim/World.kt`.
- **Accettazione:** lo scenario passa in C++ e Kotlin; la posizione a un orario dato è identica nei tre (riferimento, C++, Kotlin); i due client rendono i viaggiatori lungo il percorso. Il feedback visivo manuale è facoltativo.
- **Rischi:** la ricerca dei percorsi deve essere deterministica e il risultato va scritto nei dati, altrimenti il gioco paga il costo a ogni avvio.
- **Taglia:** L. **Dipende da:** B1.4. Issue: [progliodario/aethermoor#231](https://github.com/progliodario/aethermoor/issues/231).
- **Fatto (24 novembre 2026).** Differenza dal progetto: il viaggiatore cammina in linea retta, non sulle caselle di strada. Le strade del
  mondo dipendono dal seme (sono rumore, spec 09), quindi un percorso scritto nei dati varrebbe per un solo mondo; e la tappa è un
  avamposto fatto a mano, raggiunto da strade diverse a ogni seme. Il viaggiatore resta alla tappa da un quarto a tre quarti del giorno
  (`walk` nei dati, scritto da `tools/make_caravan.py`), cammina al passo vicino alle tappe e cambia tappa a mezzanotte, a metà strada,
  dove nessuno lo vede. Scenario `traveller_walks` nei tre; la resa visiva su hardware non è dimostrata dalla CI e resta feedback facoltativo.
- **Fatto (28 dicembre 2026).** Odo ora ha `vehicle_art` nel pack e il suo carro generato viene disegnato vicino a lui su desktop e
  Android, con il lato determinato dal verso in cui guarda. È solo presentazione: viaggio, posizione, collisioni e salvataggi non cambiano.

##### B3.2 Paesani alla festa

> **Fatta (23 novembre 2026, terzo batch).** Come progettato, con due scelte: le persone non camminano, la condizione di presenza è calcolata
> quando sono generate (`when`, spec 09), e i vettori `worldgen_chunks` la controllano per ogni persona invece di uno scenario a parte; e i
> paesani partono per la festa dei vicini (come già dicevano i loro dialoghi), mentre ogni città della regione in festa ha tre ospiti in
> piazza (tre posti nuovi dei timbri delle città, carattere `2`).
- **Cosa:** il giorno di festa di una regione, i paesani dei villaggi vicini vanno alla locanda della città per la giornata. Sono residenti con una condizione (giorno di festa e regione) e non sono solidi.
- **Perché:** oggi il paesano augura buona festa e dice che "metà del villaggio è andata alla festa", ma non ci va nessuno (voce 5 di 8.4).
- **Come:** si riusa il meccanismo dei residenti (`when` e `role_when` nei dati di mondo). Nessuno stato nuovo nel salvataggio. Il vicinato si definisce nel generatore degli insediamenti.
- **File:** `docs/spec/07-quests-and-dialogue.md`, `docs/spec/09-worldgen.md`, `tools/make_settlers.py`, `tools/make_feasts.py`, `data/base/worlds/`, `tools/conformance_m4.py`.
- **Accettazione:** lo scenario `feast_gathering` passa in C++ e Kotlin; nel test il villaggio è vuoto il giorno di festa; il proprietario lo vede.
- **Taglia:** M. **Dipende da:** niente. Issue: [progliodario/aethermoor#232](https://github.com/progliodario/aethermoor/issues/232).

#### B4 Sfide a tempo (8.4, voce 3)

##### B4.1 Sfide a tempo

> **Fatta (23 novembre 2026, secondo batch).** Due scelte diverse dal progetto: una missione scaduta non si consegna più (non conta e non
> paga) invece di dare solo il premio senza il di più, così il "di più" è tutto il premio (il pezzo raro); e il giorno di inizio è un campo
> facoltativo del progresso (`day`), che i lettori vecchi ignorano: per la spec 12 un campo facoltativo non cambia la versione, quindi il
> salvataggio resta alla versione 1 e la sua copia congelata ha due casi in più (`timed_quests`). Le quattro prove sono di `make_trials.py`.
- **Cosa:** una missione può avere un limite di tempo in giorni di mondo (`time_limit_days`; un giorno dura 20 minuti, `docs/spec/08`). Consegnata in tempo dà un premio in più; scaduta, si può ricominciare. Quattro sfide, una per stagione, pagate con un pezzo raro. Il diario mostra i giorni che restano.
- **Perché:** chi ha finito tutto non ha una ragione per tornare in fretta. Le taglie, le cacce delle stagioni e le botteghe si ripetono già, ma senza fretta.
- **Come:** un campo nuovo nello schema della missione (`schemas/quest.schema.json`); la regola in `docs/spec/07`; il conteggio nel riferimento (`tools/reference/story.py`); il timer nel salvataggio (versione 2, con la copia di B1.5).
- **File:** `schemas/quest.schema.json`, `docs/spec/07`, `docs/spec/08`, `tools/reference/story.py`, `tools/conformance_m4.py`, `desktop/src/sim/story.cpp`, `desktop/src/app/main.cpp`, `android/core/src/main/kotlin/io/github/progliodario/aethermoor/core/sim/Story.kt`, `data/base/quests/`.
- **Accettazione:** `timed_in_time` e `timed_expired` passano in C++ e Kotlin; `validate_data` controlla il campo; il salvataggio versione 2 si carica dalla copia.
- **Dipende da:** B1.5. Taglia: L. Issue: [progliodario/aethermoor#233](https://github.com/progliodario/aethermoor/issues/233).

#### Decisione di G1 che serve per il periodo A breve

Le decisioni dalla sezione 8 che servono subito (Alpha 0.1, protezione del ramo, impostazioni del repository) sono raccolte nell'issue [progliodario/aethermoor#234](https://github.com/progliodario/aethermoor/issues/234), con la raccomandazione del programma per ciascuna.

### 5.2 A medio (C1-C6): verso Alpha 0.2 e Beta 0.5

**Obiettivo:** chiudere le consegne di M5 (thread di streaming), M6 (vita), M7 (compagni), M8 (progressione) e le misure di M2 su Android.

#### C1 Casa e oggetti

##### C1.1 Stanze del cottage
- **Cosa:** tre stanze in più per il cottage, comprate da un falegname di Fenwick (una persona nuova nei dati del mondo) con oro, legna e ferro. Una stanza è una zona della stessa mappa e dà posti per i mobili (`data/base/home.json`). Il salvataggio tiene l'insieme delle stanze.
- **Perché:** oggi c'è una casa sola, con sei posti per i mobili e quattro in giardino. È la voce 6 di 8.4.
- **File:** `data/base/home.json`, `data/base/furnishings/`, `schemas/home.schema.json`, `docs/spec/06-items.md`, `tools/make_home.py`, `tools/make_furnishings.py`, `desktop/src/sim/world.cpp`, `android/core/.../sim/World.kt`.
- **Accettazione:** vettori per l'acquisto e la posa dei mobili; la copia di salvataggio versione 2 si carica; i due client disegnano i posti nuovi; `balance_report` non cambia.
- **Dipende da:** B1.5. Taglia: M. Issue: [progliodario/aethermoor#235](https://github.com/progliodario/aethermoor/issues/235).
- **Fatto (24 novembre 2026).** Differenze dal progetto: le stanze sono già nella mappa (un annesso a est della casa, nel timbro del
  cottage), e comprarle non cambia le caselle: una stanza è dell'Ospite quando ha il suo flag della storia, e solo allora i suoi
  tappeti (un'arte per stanza) sono posti per i mobili. Così il salvataggio non ha un campo nuovo (i flag ci sono già) e non serve la
  versione 2. Il falegname si chiama Garrick (c'è già un venditore Hobb) e sta al cottage, accanto all'annesso, non a Fenwick: lì
  sarebbe entrato nei fotogrammi del test di fumo. Lo scenario `cottage_rooms` è in `tools/conformance_m3.py`, accanto a
  `furniture_home`; la resa dell'annesso su hardware non è dimostrata dalla CI e resta feedback facoltativo.

##### C1.2 Affissi scelti
- **Cosa:** all'incudine, per un pezzo con un affisso tirato a sorte, si può pagare (oro e un materiale raro) per vedere altri tre affissi del suo tipo e tenerne uno, una sola volta per pezzo. L'olio di tempra resta com'è.
- **Perché:** è la voce 8 di 8.4 e chiude la parte di M8 sugli affissi.
- **File:** `docs/spec/06-items.md`, `tools/make_affixes.py`, `tools/make_common_affixes.py`, `tools/reference/combat.py`, `tools/conformance_m5.py`, `desktop/src/sim/world.cpp`, `android/core/.../sim/World.kt`.
- **Accettazione:** lo scenario `affix_choice` (costo, tre offerte estratte in modo deterministico, una tenuta) passa in C++ e Kotlin; il salvataggio tiene il tiro scelto; `balance_report` a zero valori anomali.
- **Dipende da:** B1.5. Taglia: M. Issue: [progliodario/aethermoor#236](https://github.com/progliodario/aethermoor/issues/236).
- **Fatto (24 novembre 2026).** Differenze dal progetto: il prezzo è un oggetto, il prisma degli affissi (fatto all'incudine con un
  nucleo di golem, due polveri di stelle e due minerali di ferro, venduto a Ironspine per 300 monete), così si usa come l'olio di tempra;
  non c'è il limite di una volta per pezzo, perché ogni cambio costa un prisma. I "tipi" sono famiglie nei dati (`affix_family`): i
  quattro affissi di ognuno dei sei pezzi comuni (tre offerte, nessuna estrazione) e le sei coppie dello spadone e della piastra da
  cavaliere (tre estratte su cinque). Le offerte si guardano su una copia del flusso `loot`, quindi guardare non costa nulla. Lo
  scenario `affix_choice` è in `tools/conformance_m3.py` (dove sta `temper_affix`), con due salvataggi. Il pannello è la terza
  pagina di quello di creazione, nei due client; la resa visiva resta verificabile con feedback facoltativo, non è un blocco di sviluppo.

#### C2 Compagni

##### C2.1 Compagni scelti
- **Cosa:** fino a tre compagni: quello del protagonista e due altri, scelti tra quattro persone del mondo che la storia già conosce. La proposta è Odo, Brannoc, Lark e Corvin, sbloccate da un atto della storia. Il compagno attivo si sceglie nel menu del gruppo. Vanno completate le abilità di coppia della spec 18.
- **Perché:** è la voce 7 di 8.4. Oggi c'è un compagno per protagonista (spec 10). M7 chiede anche il party da tre e le abilità di coppia, che non risultano fatte.
- **Come:** la spec 10 si estende a un gruppo di tre; la regola di seguire e combattere resta la stessa per ciascun compagno. Il salvataggio tiene il gruppo e il compagno attivo (versione 2, con la copia di B1.5).
- **File:** `docs/spec/10-companions.md`, `docs/spec/18-protagonists.md`, `tools/make_companions.py`, `tools/reference/combat.py`, `data/base/companions/`, `desktop/src/sim/world.cpp`, `android/core/.../sim/World.kt`, `desktop/src/app/main.cpp`.
- **Accettazione:** lo scenario `party_of_three` passa in entrambi i client; le abilità di coppia sono nei vettori; il menu funziona con tastiera, mouse e tocco.
- **Rischi:** più compagni significano più combattimento: il bilancio va ricontrollato con `balance_report` (combattimenti facili, sempre).
- **Dipende da:** B1.5. Taglia: L. Issue: [progliodario/aethermoor#237](https://github.com/progliodario/aethermoor/issues/237).
- **Fatto (24 novembre 2026).** Differenze dal progetto: segue un compagno alla volta (il "compagno attivo" del progetto), gli altri
  aspettano, e nessun limite di tre; non c'è un menu del gruppo, ma un comando che passa al prossimo (`O`, il pulsante `Altro`), come i
  tag. I compagni nuovi non sono Odo, Brannoc, Lark e Corvin (sono persone, e i compagni sono piccole creature disegnate con l'arte delle
  creature), ma i quattro randagi del cottage, che il vecchio Tam lascia portare via: Biscotto (il cane rimasto dalla carovana di
  Odo), Gufetto, Furbo e Brace. Ognuno tiene il suo legame. Le abilità di coppia della spec 18 non ci sono: restano da progettare.
  Scrivendo i salvataggi del gruppo è venuto fuori che il riferimento Python non salvava il compagno; ora lo salva. Scenario
  `party_of_companions` con due salvataggi.

#### C3 Gideon

##### C3.1 Dungeon di Gideon
- **Cosa:** la base di Gideon viene attaccata da ondate di avventurieri: cinque ondate, tre stanze, due tipi di trappola, una ricompensa di materiali e un titolo. La modalità è specificata prima di essere scritta (spec 18 e spec 05). La variante ridotta è il ripiego previsto dalla roadmap (sezione 4, valvola 4).
- **Perché:** è la voce 9 di 8.4 e la modalità che manca a M9.
- **File:** `docs/spec/18-protagonists.md`, `docs/spec/05-combat-v1.md`, `data/base/enemies/` (avventurieri, nuovi), `tools/make_*.py`, `desktop/src/sim/`, `android/core/.../sim/`.
- **Accettazione:** la sezione di spec definisce la modalità; i vettori coprono una partita intera; la modalità è raggiungibile dalla base di Gideon in entrambi i client.
- **Rischi:** è la voce più grande del periodo medio, e la più facile da allargare. L'implementatore definisce la portata dopo la spec e la mantiene entro i criteri di accettazione.
- **Dipende da:** niente (prima la spec). Taglia: L (XL senza la variante ridotta). Issue: [progliodario/aethermoor#238](https://github.com/progliodario/aethermoor/issues/238).
- **Fatto (24 novembre 2026), forma ridotta selezionata per il progetto.** Differenze dalla proposta: il Dungeon non è il trono della
  Cenere ma un sito nuovo accanto al Santuario della Cenere (un landmark e un timbro); le trappole non si posano come mobili ma sono
  fosse fisse del Dungeon, armate da Grubb in cambio di materiali (un flag per tipo); gli avventurieri non hanno abilità proprie (il
  chierico non cura), solo statistiche e l'arciere un attacco da quattro caselle, e marciano verso il nucleo finché il giocatore non si
  avvicina. Una difesa non si salva. Scenari `defense_won` e `defense_lost`; la CI copre le regole e i vettori, mentre l'ispezione visiva su hardware resta facoltativa.

#### C4 Prestazioni su Android e thread di streaming

##### C4.1 Streaming con thread
- **Cosa:** i chunk davanti al giocatore si generano su un thread di lavoro (desktop: un thread; Android: un thread in background). Il thread principale li consuma in un punto fisso del tick, in un ordine fisso: così la simulazione resta deterministica.
- **Perché:** è la consegna di M5 che manca (il piano la chiedeva, oggi la generazione è sul thread principale) e il rimedio del rischio R4 (prestazioni su mobile).
- **File:** `desktop/src/core/`, `desktop/src/data/world_data.cpp`, `desktop/src/app/main.cpp`, `android/core/.../WorldGen.kt`, `android/game/.../AethermoorGame.kt`, `docs/spec/03-systems-order.md`, `docs/spec/09-worldgen.md`.
- **Accettazione:** i vettori `chunk_window` e `worldgen_chunks` restano identici in entrambi i client; un test di tempo di frame nei test JVM; lo smoke test del desktop è verde; un job ThreadSanitizer gira di notte.
- **Rischi:** i bug di concorrenza non si vedono senza compilatore: la mitigazione è il punto di consegna fisso e il job di sanitizzazione. Il determinismo è difeso dai vettori.
- **Dipende da:** B1.4. Taglia: L. Issue: [progliodario/aethermoor#239](https://github.com/progliodario/aethermoor/issues/239).
- **Fatto (25 novembre 2026).** Differenza dal progetto: il thread non consegna la finestra, ma prepara l'anello dei 24 chunk a distanza
  3, chiesto dopo ogni spostamento della finestra; `keep_around`/`keepAround` prende un chunk pronto e genera subito quelli che non lo sono,
  nello stesso punto del tick di prima. Così il determinismo non dipende dal thread (la generazione è una funzione pura) e i vettori non
  cambiano. Desktop: un `std::thread` per archivio, con mutex e due variabili di condizione; Android: un esecutore a un thread, demone, per
  tutta l'app. Test: `[streaming]` in `desktop/tests/performance_test.cpp` e `theChunksMadeAheadOnAThreadAreTheChunksMadeAtOnce` in
  `PerformanceTest.kt`; il job notturno `thread sanitizer (streaming)` (opzioni CMake `AETHER_HEADLESS_ONLY` e `AETHER_WERROR`).

##### C4.3 Tutorial Android senza sovrapposizioni
- **Cosa:** mantenere la scheda tutorial Android in un safe lane adattivo senza coprire ritratto, HUD, tracker, interazione o comandi touch. Il layout si adatta a orientamento, rapporto d'aspetto e testo localizzato; se nessuna geometria è libera, il consiglio resta in coda e il timer si ferma.
- **Perché:** gli screenshot reali in portrait e landscape mostravano la scheda nella fascia superiore: l'ordinata fissa era calcolata come se la camera avesse origine in basso, mentre il renderer usa coordinate y-down. Le schermate portrait mostravano anche conflitto tra barra HP, clock e tracker.
- **Come:** calcolare la card in punti logici, misurare il testo avvolto, ridurne la larghezza e provare le intersezioni con rettangoli touch attivi; riposizionare intestazione, navigazione e minimappa in regioni distinte. Escludere anche una sagoma conservativa del protagonista, ricavata dall'ancora dei piedi e dalla stessa trasformazione camera/tile del renderer Android; se la card non trova spazio, non disegnarla e fermare il timer. Culling degli NPC/nemici fuori camera per ridurre il costo del passaggio entità. Non cambiare simulazione o renderer desktop.
- **File:** `android/core/src/main/kotlin/**/AndroidHudGeometry.kt` e test JVM, `android/game/.../AethermoorGame.kt`, spec 15/16/09, roadmap e changelog.
- **Aggiornamento (1 gennaio 2027):** in landscape il pulsante Opzioni non occupa più l'ultimo slot della prima riga sopra il protagonista; segue i comandi compagno e le abilità nella seconda riga (o nella successiva in caso di overflow). La posizione portrait resta invariata. Il medesimo calcolo determina le righe aggiuntive per minimappa e layout.
- **Ulteriore protezione del protagonista:** la card usa ora anche un rettangolo di esclusione conservativo per l'intera sagoma del personaggio e l'ombra, calcolato dall'ancora dei piedi con la medesima camera e scala tile del rendering. Su viewport stretti la card può ridursi; se nessuna larghezza risulta libera, resta nascosta e il timer si ferma. Aggiunti test JVM per riduzione e yield.
- **Accettazione:** test geometrici portrait 393x852 dp, landscape 1536x709 dp, landscape corto, sovrapposizioni tutorial/controlli, overflow di riga e densità; Android ktlint/Detekt, test JVM/APK e desktop Linux/Windows verdi. La conferma del proprietario del 2 gennaio 2027 chiude il riscontro di sovrapposizione; feedback visivo futuro è facoltativo.
- **Rischi:** i test geometrici coprono coordinate rappresentative ma non sostituiscono la verifica visiva sul dispositivo; i valori vanno mantenuti coerenti con il layout touch modificabile.
- **Dipende da:** nessuna. Taglia: M. Issue: [progliodario/aethermoor#300](https://github.com/progliodario/aethermoor/issues/300).

##### C4.2 Misure su Android
- **Cosa:** (a) test di prestazione JVM con budget per chunk e tick; (b) test strumentato nightly su emulatori API 30 e 34 per avvio, rotazione, pausa e ripresa; (c) texture gestite che consentono il rebuild dopo perdita GL; (d) diagnostica su dispositivo e frame-time per tre scene della checklist release.
- **Perché:** M2 e M5 richiedono la qualificazione grafica su hardware. Esistono trace Android aggregati, ma non misure distinte per le tre scene né una prova che provochi realmente la perdita del contesto GL.
- **File:** `android/core/src/test/`, `android/app/src/androidTest/` (nuovo), `.github/workflows/nightly.yml` (nuovo), `android/game/.../TextureCache.kt`, `docs/dev/release-checklist.md`, `docs/design/performance.md` (nuovo).
- **Accettazione:** workflow notturno verde e report CI documentato; gli archivi Android reali sono registrati in `docs/design/performance.md`; le letture per Fenwick, villaggio e combattimento restano un gate pre-release distinto e non sono desumibili dagli archivi aggregati.
- **Rischi:** l'emulatore non è un telefono. I numeri di CI servono per confrontare, non per dichiarare "60 FPS".
- **Dipende da:** C4.1 per i numeri finali. Taglia: M. Issue tecnica originaria chiusa: [#240](https://github.com/progliodario/aethermoor/issues/240). Follow-up di qualificazione release: [#305](https://github.com/progliodario/aethermoor/issues/305).
- **Fatto in parte (25 novembre 2026).** (a) `desktop/tests/performance_test.cpp` e `core/PerformanceTest.kt`: 300 chunk e 600 tick con
  budget di 25 ms e 4 ms, numeri stampati dalla CI. (b) `.github/workflows/nightly.yml` con `android/app/src/androidTest/.../LifecycleTest.kt`
  su API 30 e 34; gira anche sulle PR che cambiano il workflow o il test. Differenza dal progetto: il test non conserva una partita (parte
  dalla schermata del titolo) ma controlla che attività e gioco restino gli stessi e che le texture siano gestite. (c) Le texture dell'arte
  e del font sono gestite (`PixmapTextureData` con il pixmap tenuto). (d) Il 2 gennaio 2027 sono stati archiviati due trace Android aggregati in
  `docs/design/performance.md`; restano le misure distinte per Fenwick, villaggio e combattimento.
- **Fatto in parte (28 dicembre 2026).** Il pack base usa `data/base/document-index.json`, generato da `tools/make_pack_index.py` dai
  campi `id` effettivi e verificato in CI. Desktop e Android caricano l'indice, con fallback allo scan per pack senza indice o con indice
  non valido. I test prestazionali confrontano la mediana di cinque caricamenti indicizzati con cinque caricamenti via scan sugli stessi
  documenti e controllano che entrambe le mappe di ID coincidano. La CI ha misurato 20,524 ms contro 403,961 ms su Windows MSVC,
  9,960 ms contro 108,981 ms su Linux GCC e 6,119 ms contro 78,638 ms sul JVM Android; il confronto completo è in
  `docs/design/performance.md`. Non sono misure di un telefono reale.
- **Fatto in parte (28 dicembre 2026).** Desktop usa una chiave composta con ricerca trasparente nell'`unordered_map`, senza allocare
  la stringa concatenata a ogni cache hit; Android usa una data class come chiave e normalizza la variante assente a stringa vuota per
  conservare l'identità precedente. I test coprono ricetta, variante e bucket; i benchmark confrontano cinque mediane di 200.000 lookup
  su 256 voci. I tempi isolano la chiave e non rappresentano il frame completo, che include rasterizzazione e upload GPU.
- **Fatto in parte (batch corrente).** Il raster delle ricette, la preparazione del font/pack e la costruzione iniziale del mondo
  sono spostati fuori dal ciclo dei frame su entrambi i client; i worker sono due, con massimo otto ricette in volo e priorità iniziale
  all'arte del protagonista. Gli upload SDL/OpenGL restano sul thread del renderer e hanno un budget di 3 ms per frame. Il prefetch dei
  chunk parte dopo il ripristino attorno alla posizione effettiva del giocatore. Anche autosalvataggio/serializzazione sono fuori dal frame
  loop, con attese solo nei passaggi che devono preservare l'ordine degli slot. Le luci sono indicizzate per arte su entrambi i client e
  raggruppate in un unico invio geometrico su desktop. I log separano scena, atmosfera, luci, ambience e UI. Resta obbligatoria la misura
  fisica per scena (Fenwick, villaggio e combattimento); la CI e i trace aggregati non sostituiscono tale gate.

#### C5 Una settimana di gioco

##### C5.1 Una settimana di gioco
- **Cosa:** una settimana di tempo di mondo a script (coltivare, cucinare, vendere, cacciare, una festa, cambi di tempo, viaggiatori) nel riferimento e nei due client, con invarianti: l'oro non va mai sotto zero, nessuna missione resta bloccata, i prezzi restano nei limiti, il salvataggio fa il giro completo. In più una tabella che collega i nomi delle suite della M1 e della M6 (nel piano) ai file reali (`docs/design/suites.md`).
- **Perché:** la M6 chiede "una settimana di gioco senza anomalie", e non esiste. I nomi delle suite del piano (`crafting_quality`, `economy_price`, `time_season`, `weather`, `stats_derived`, `xp_table`, `condition_eval`) non corrispondono ai file: i casi ci sono, con altri nomi.
- **File:** `tools/conformance_m5.py`, `tools/reference/`, `desktop/tests/conformance_test.cpp`, `android/core/src/test/`, `tools/make_suites_map.py` (nuovo).
- **Accettazione:** lo scenario `week_of_play` passa nelle tre implementazioni; `docs/design/suites.md` è generato e controllato in CI.
- **Dipende da:** B2.1 e B3.1. Taglia: M. Issue: [progliodario/aethermoor#241](https://github.com/progliodario/aethermoor/issues/241).
- **Fatto (24 novembre 2026).** Lo scenario `week_of_play` è nel modulo dei combattimenti (`tools/conformance_m3.py`, che ha già
  coltivare, cucinare e negozi), non in un `conformance_m5.py` nuovo: il suo caso è nella suite `combat`, eseguita dai due client, e
  due suoi salvataggi sono nelle copie congelate. Le invarianti sono un test del riferimento (`test_a_week_of_play_keeps_its_invariants`).
  Scrivendolo è venuto fuori un difetto: le missioni che chiedono oggetti si contavano solo a un'uccisione, a una parola o a una cassa;
  ora la borsa si conta a ogni tick (spec 07), nei tre.

#### C6 Musica e ambiente (differita, non bloccante)

##### C6.1 Sintetizzatore
- **Cosa:** un sintetizzatore costruito su rumore filtrato, per riaccendere musica e ambiente.
- **Perché:** il vecchio risultato sonoro non era soddisfacente. Musica e ambience restano spente (`CLAUDE.md`); l'implementatore sceglie in autonomia se investire in una nuova identità sonora.
- **File:** `docs/spec/14-audio.md`, `tools/make_sfx.py`, `tools/compose.py`; la nuova palette si sviluppa autonomamente quando entra in priorità, senza riattivare il mix esistente.
- **Accettazione:** la nuova palette ha identità coerente, livelli e mix verificati con test automatici e controlli tecnici; i bus restano a volume zero finché il nuovo sistema non supera i criteri di qualità.
- **Taglia:** M. **Differita** per qualità: musica e ambience restano disattivate; lo sviluppo di una nuova palette è autonomo e non blocca le altre attività. Issue: [progliodario/aethermoor#242](https://github.com/progliodario/aethermoor/issues/242).

### 5.3 Contenuti (D1-D4): release 0.6, 0.7, 0.8, 0.9

**Obiettivo:** i protagonisti 1-8 completi, a ondate, con il template della roadmap (M9, punti 1-7). Un protagonista per volta, due per ondata, una release per ondata.

**Il modello di lavoro per ogni protagonista** (dalla roadmap, M9):

1. Specifica della storia laterale in `docs/spec/18-protagonists.md` (`/spec-change`).
2. Storia laterale: tre missioni, con un finale che il giocatore sceglie con un dialogo. Proposta: il finale cambia un titolo o un oggetto, non il finale della trama principale.
3. Arte (ricette e rig) solo se servono personaggi o luoghi nuovi.
4. Audio: solo effetti sonori (musica e ambiente restano spenti).
5. Testi IT ed EN.
6. Bilanciamento: `balance_report` a zero valori anomali; scenario di giocata.
7. Test di regressione: i test che contano i contenuti (desktop e Android) si aggiornano nello stesso batch.

#### D1 Ondata 9a

> **Fatta (23 novembre 2026, quarto batch).** Le due storie laterali sono di `tools/make_side_stories.py` (spec 18, "Side stories"), con
> due persone nuove ad Aldermere; un test (`tools/tests/test_side_stories.py`) le gioca dall'inizio a ciascuno dei due finali con il
> riferimento, al posto di uno scenario dei vettori (le storie usano solo condizioni ed effetti già coperti dai vettori `story`). Il
> controllo di Verdalis: tre sotterranei (Grunmoor Barrow, Mossveil Cellar e Mint Hollow, come li chiama il catalogo), più dei due chiesti; le
> sue creature vanno dal livello 1 al 4 e non al 12, perché i livelli salgono con il pericolo delle altre regioni (spec 09): la cosa
> resta così, i combattimenti devono restare facili.
- **Cosa:** per Ren e Haruka, una storia laterale ciascuno (tre missioni, un finale a scelta). Per Ren va controllato che Verdalis sia completa (livelli da 1 a 12, due sotterranei) confrontando il catalogo.
- **Perché:** M9 chiede altre storie per protagonista; la prima ondata è la più vicina a un'esperienza completa.
- **File:** `data/base/quests/`, `data/base/dialogues/`, `data/base/i18n/`, `docs/spec/18-protagonists.md`, `tools/make_stories.py` (o un generatore nuovo), `desktop/tests/`, `android/core/src/test/`.
- **Accettazione:** ciascuno dei due è giocabile dall'inizio alla fine nello scenario; il grafo delle missioni è raggiungibile (`validate_data`); `balance_report` a zero valori anomali.
- **Dipende da:** B1.4 e C5.1. Taglia: XL (per protagonista). Issue: [progliodario/aethermoor#243](https://github.com/progliodario/aethermoor/issues/243).

#### D2 Ondata 9b

> **Fatta (23 novembre 2026, quinto batch).** Con lo stesso generatore e lo stesso test di D1: Daichi ("The Bucket Brigade", la capitana
> Wren Hale) e Sakura ("The Unfinished Proof", l'astronoma Ottilie Brask), tutte e due ad Aldermere.
- **Cosa:** lo stesso modello per Daichi (Ironspine) e Sakura (Lumeria).
- **Dipende da:** D1. Taglia: XL (per protagonista). Issue: [progliodario/aethermoor#244](https://github.com/progliodario/aethermoor/issues/244).

#### D3 Ondata 9c

> **Fatta (23 novembre 2026, quinto batch, con D2).** Marco ("Salt of the Earth", la cuoca Bruna Calder) e Yuki ("The Honest Thief",
> la custode Ilse Marrow), ad Aldermere, con lo stesso generatore e lo stesso test.
- **Cosa:** lo stesso modello per Marco (Tidehaven) e Yuki (Sunscar).
- **Dipende da:** D2. Taglia: XL (per protagonista). Issue: [progliodario/aethermoor#245](https://github.com/progliodario/aethermoor/issues/245).

#### D4 Ondata 9d

> **Fatta (23 novembre 2026, sesto batch).** Lena ("The Last Diagnosis", il dottor Aurel Finch) e Gideon ("The Debts of a King", la
> fornaia Dorrit Ash), ad Aldermere. La storia di Gideon non dipende dal Dungeon (C3.1): racconta il suo passato di re attraverso i
> profughi delle Terre di Cenere, e il Dungeon resta una voce a sé.
- **Cosa:** lo stesso modello per Lena (Frostveil) e Gideon (Ashen Wastes). Per Gideon, la storia laterale si lega a C3.1 (il Dungeon) oppure alla sua variante ridotta.
- **Dipende da:** D3 e C3.1. Taglia: XL (per protagonista). Issue: [progliodario/aethermoor#246](https://github.com/progliodario/aethermoor/issues/246).

### 5.4 Verso la 1.0 (E1-E4)

**Obiettivo:** le consegne di M10 (rifinitura) e M11 (pacchetti e documentazione); la firma dipende soltanto dalla disponibilità tecnica del provider e dei segreti.

#### E1 Qualità, log e lingue

##### E1.1 Modalità qualità
- **Cosa:** un'impostazione di qualità grafica (bassa, normale, alta): numero di passaggi di luce, ombre morbide, dimensione delle texture cotte, effetti. Al primo avvio il gioco propone la qualità in base al dispositivo. Un budget di memoria controllato dai test su desktop e Android.
- **Perché:** M10 la chiede; oggi non c'è. Serve per i telefoni deboli (rischio R4).
- **File:** `docs/spec/16-input.md`, `docs/spec/13-vector-art.md`, `desktop/src/app/main.cpp`, `android/game/.../AethermoorGame.kt`.
- **Accettazione:** l'impostazione è nel menu opzioni e si salva; il test del budget passa su entrambi i client.
- **Dipende da:** C4.2. Taglia: M. Issue: [progliodario/aethermoor#247](https://github.com/progliodario/aethermoor/issues/247).
- **Fatto (25 novembre 2026).** Spec 13 "Quality": tre livelli con il bucket più grande (64, 128, 256), l'acqua che si muove, gli angoli
  del terreno e le ombre lunghe; il budget delle texture (32, 128, 512 MiB) è controllato dal riferimento e dai due client. Differenza dal
  progetto: non ci sono "passaggi di luce" o "ombre morbide" da scalare (le luci sono un velo solo); la qualità tocca ciò che costa davvero.
  Al primo avvio il gioco sceglie (desktop alta, Android dalla memoria) e la scelta si vede nelle impostazioni.

##### E1.2 Log dei crash
- **Cosa:** a un errore non gestito, il gioco scrive un file di testo con l'errore e gli ultimi messaggi nella cartella dei salvataggi. Il menu opzioni lo apre o lo copia. Nessuna rete, nessun invio (`CLAUDE.md`, regola 8).
- **Perché:** M10 lo chiede ("crash reporter locale"). Il proprietario lo usa per segnalare i problemi che vede.
- **File:** `desktop/src/app/main.cpp`, `android/game/.../AethermoorGame.kt`, `docs/spec/12-save-format.md`.
- **Accettazione:** un errore forzato in un test scrive il file su entrambi i client; niente lascia il dispositivo.
- **Taglia:** S. Issue: [progliodario/aethermoor#248](https://github.com/progliodario/aethermoor/issues/248).
- **Fatto (24 novembre 2026).** Differenza dal progetto: Android non ha un menu delle opzioni, quindi il log non si apre da lì. All'avvio
  dopo l'errore la schermata del titolo, nei due client, dice una volta dov'è il file (rinominato `crash_last.txt`), e Android lo copia
  negli appunti. Il log tiene gli ultimi 40 avvisi mostrati. I test (`desktop/tests/crash_log_test.cpp`, `CrashLogTest.kt`) forzano un
  errore e rileggono il file.

##### E1.3 Traduzioni e accessibilità
- **Cosa:** rileggere tutti i testi in italiano e in inglese contro la guida al tono e correggere quello che non torna; scrivere `docs/dev/accessibility.md` (contrasto, dimensione del testo, l'opzione dei lampi, il tocco con una mano, un controllo per il daltonismo) e testare ciò che si può testare.
- **Perché:** M10 chiede la localizzazione revisionata e la checklist di accessibilità. Oggi il controllo è automatico (`check_translations`), la revisione no.
- **File:** `data/base/i18n/`, `docs/dev/accessibility.md` (nuovo), `docs/glossary.md`.
- **Accettazione:** `check_translations` dà 0 testi da guardare; la checklist è completa e linkata dai README.
- **Taglia:** M. Issue: [progliodario/aethermoor#249](https://github.com/progliodario/aethermoor/issues/249).
- **Fatto (24 novembre 2026).** Differenza dal progetto: la rilettura di tutti i testi non è stata fatta a mano da una persona; al suo
  posto il controllo delle traduzioni tiene ora i termini del glossario in ogni testo (dodici termini, `GLOSSARY` di
  `tools/check_translations.py`), e i testi che li usano in un altro senso sono elencati dopo uno sguardo. La lista di controllo
  (`docs/dev/accessibility.md`) dice che cosa c'è e che cosa manca; il contrasto dei testi è controllato da un test, il controllo per il
  daltonismo è la differenza di luminosità tra gli stati che il colore distingue. Il glossario è aggiornato.

#### E2 Comandi su Android

##### E2.1 Rimappatura su Android
- **Cosa:** il desktop ha la rimappatura dei tasti (F4). Android ne ha bisogno sua: posizione e dimensione dei pulsanti sul tocco, salvate nelle impostazioni, con un ripristino.
- **Perché:** M10 chiede la rimappatura e l'editor del layout tattile; su Android non ci sono.
- **File:** `docs/spec/16-input.md`, `android/game/.../InputController.kt`, `android/game/.../AethermoorGame.kt`.
- **Accettazione:** l'editor si apre dalle impostazioni; il layout sopravvive a un riavvio e a una rotazione.
- **Dipende da:** B1.2. Taglia: L. Issue: [progliodario/aethermoor#250](https://github.com/progliodario/aethermoor/issues/250).
- **Fatto (25 novembre 2026).** Differenza dal progetto: l'editor si apre dal pulsante `Disposizione` del diario (Android non ha un menu
  delle impostazioni) e muove i quattro pulsanti d'azione (Schivata, Colpo, Parata, Analizza), non quelli dei pannelli. La logica è in
  `core/TouchLayout.kt` (testata: il file delle impostazioni, la rotazione, i bordi dello schermo); la disposizione è in millesimi dello
  schermo, quindi resta dopo una rotazione. La CI verifica la persistenza e la geometria, non il rendering fisico; il feedback manuale resta facoltativo.

##### E2.2 Controller su Android
- **Cosa:** il piano (documento 04) dice che il controller su Android non c'è. Prima si verifica il codice (`InputController`), poi si mappa un controller con le stesse azioni del desktop (spec 16).
- **Perché:** M7 chiede "touch e controller" per i comandi dei compagni.
- **File:** `docs/spec/16-input.md`, `android/game/.../InputController.kt`.
- **Accettazione:** un controller gioca su Android con le stesse azioni e gli stessi tasti del desktop.
- **Taglia:** M. Issue: [progliodario/aethermoor#251](https://github.com/progliodario/aethermoor/issues/251).
- **Fatto (25 novembre 2026).** `game/GamePad.kt` con gdx-controllers 2.2.4: il primo controller collegato; i pulsanti dei pannelli
  arrivano al gioco come i tasti della tastiera per la stessa azione (`PadInput`), quelli del combattimento passano da `InputController.read`.
  Sul titolo `B` non fa nulla (Indietro uscirebbe dall'app). Un controller fisico non è disponibile alla CI; la verifica manuale è facoltativa.

#### E3 Pacchetti e firma

##### E3.1 Pipeline di rilascio
- **Cosa:** su un tag `v*`: uno zip per Windows, un tar.gz per Linux (AppImage più avanti), l'APK o l'AAB per Android, `SHA256SUMS`, un SBOM e una bozza di release con i file allegati. La lista di rilascio (B1.6) va seguita.
- **Perché:** M11. Oggi `release.yml` crea solo la bozza, senza file.
- **File:** `.github/workflows/release.yml`, `.github/workflows/ci-desktop.yml`, `.github/workflows/ci-android.yml`, `docs/dev/release-checklist.md`.
- **Accettazione:** il workflow di prova produce una bozza con tutti i file; i checksum e lo SBOM corrispondono. L'implementatore decide quando la checklist completa giustifica il tag pubblico.
- **Dipende da:** B1.6. Taglia: L. Issue: [progliodario/aethermoor#252](https://github.com/progliodario/aethermoor/issues/252).
- **Fatto (25 novembre 2026).** `release.yml` chiama `ci-desktop` e `ci-android` (ora `workflow_call`), controlla che il tag sia la versione
  di `project.json`, scrive `SHA256SUMS` e l'SBOM SPDX (`tools/licenses.py --sbom`), ricontrolla le somme e crea la bozza con i file; a mano
  fa una prova senza bozza (artefatto `release-files`). Differenza dal progetto: niente AppImage e l'APK è quello di debug finché la firma
  (E3.2) non c'è. Il tag di prova e il passaggio a release pubblica rientrano nella sequenza operativa scelta dall'implementatore, dopo i gate previsti.

##### E3.2 Firma del codice
- **Cosa:** Windows: integrare SignPath se il canale del progetto è disponibile. Android: generare una keystore di release dedicata e configurare la firma tramite GitHub Actions Secrets; chiave e password non entrano mai nel repository (`CLAUDE.md`, regola 8).
- **Perché:** M11 chiede pacchetti firmati; la custodia è gestita tramite segreti CI isolati, mai nel repository o nei log.
- **File:** `.github/workflows/release.yml`.
- **Accettazione:** il workflow firma i file usando il canale SignPath e/o i GitHub Actions Secrets configurati; in assenza di credenziali, la pipeline mantiene un artefatto debug chiaramente distinto e il lavoro di release prosegue sulle altre piattaforme.
- **Dipende da:** E3.1 e disponibilità tecnica del canale di firma. Issue: [progliodario/aethermoor#253](https://github.com/progliodario/aethermoor/issues/253).

#### E4 Mod e pubblicazione

##### E4.1 Documentazione per i mod

> **Fatta (24 novembre 2026, sesto batch, con D4).** Come progettato. Il mod di esempio è una creatura (lo slime di miele) e una missione,
> con i testi nelle due lingue; il validatore accetta una cartella anche fuori dal repository e la controlla sopra i pacchetti di
> `depends`. Caricare i mod nel gioco resta dopo l'1.0 (F1): la documentazione lo dice.
- **Cosa:** completare `docs/modding/`; `tools/validate_data.py` accetta una cartella di pacchetto sulla riga di comando; un mod di esempio (una creatura e una missione) è validato in CI.
- **Perché:** M11 chiede la documentazione per chi fa mod. Oggi il validatore controlla solo il pacchetto base.
- **File:** `docs/modding/README.md`, `tools/validate_data.py`, `examples/mod-example/` (nuovo), `.github/workflows/ci-data.yml`.
- **Accettazione:** chi non conosce il progetto aggiunge una creatura seguendo solo la documentazione; il mod di esempio passa il validatore in CI.
- **Taglia:** M. Issue: [progliodario/aethermoor#254](https://github.com/progliodario/aethermoor/issues/254).

##### E4.2 Pagina di download
- **Cosa:** creare il sito documentale su GitHub Pages a partire da `docs/`, con collegamenti agli artefatti/release GitHub; itch.io resta un canale secondario per la distribuzione, non la fonte della documentazione.
- **Perché:** M11.
- **File:** `docs/` (sorgente del sito), `.github/workflows/` (un job di Pages, nuovo).
- **Accettazione:** il sito si costruisce in CI, mantiene i link aggiornati alla documentazione e punta agli artefatti pubblicati.
- **Dipende da:** E3.1. Taglia: M. Issue: [progliodario/aethermoor#255](https://github.com/progliodario/aethermoor/issues/255).

### 5.5 Dopo la 1.0 (F1)

##### F1 Dopo la 1.0
L'elenco di M12+, come unica issue di ombrello. Ogni voce diventa una sua issue quando si comincia.

- Protagonisti 9 e 10 (Slime, Aurelia); "Tre Re" (tre re della storia); aste; fotografia; nuove regioni e nuovi sotterranei; un editor visuale dei dati; Flathub; valutazione autonoma di Steam; nuove lingue.
- **Scelta:** la "validazione online" non entra nel gioco (`CLAUDE.md`, regola 8). Il prodotto resta offline; un eventuale strumento web separato non è pianificato per la 1.0 e potrà essere valutato autonomamente in seguito.
- **Taglia:** XL. Issue: [progliodario/aethermoor#256](https://github.com/progliodario/aethermoor/issues/256).

## 6. Ordine, dipendenze e porte di rilascio

### 6.1 Ordine

```text
B0 (ora) ──► B1 fondamenta ──► B2 prezzi ──► B3 viaggiatori e festa ──► B4 sfide a tempo
                 │                 │                 │
                 │                 └──────┬──────────┘
                 │                        ▼
                 │              C5 una settimana di gioco ──► Alpha 0.2
                 ▼
  C1 casa e affissi ──► C2 compagni ──► Beta 0.5
  C3 Dungeon di Gideon ─────────────────────────────┐
  C4 thread e misure su Android ────────────────────┤
                                                    ▼
                     D1 ─► D2 ─► D3 ─► D4 (release 0.6 ... 0.9)
                                                    ▼
          E1 qualità · E2 comandi Android · E3 pacchetti e firma · E4 mod e sito
                                                    ▼
                                                  1.0
```

Due tracce possono correre in parallelo (come dice la roadmap, sezione 3): i **contenuti** (D) se i sistemi sono stabili, e i **sistemi** (B, C, E). Le due tracce non toccano gli stessi file, salvo la spec dei protagonisti.

### 6.2 Dipendenze

| Se si fa | Prima serve |
|---|---|
| B4.1, C1.1, C1.2, C2.1 (cambi di salvataggio) | B1.5 (migrazioni provate) |
| qualsiasi regola nuova | B1.4 (matrice di parità) |
| E2.1 (editor del tocco) | B1.2 (spec 15) |
| C4.2 (misure su Android) | C4.1 (thread) per i numeri finali |
| C5.1 (una settimana di gioco) | B2.1 e B3.1 |
| D4 (Gideon) | C3.1 (Dungeon o variante ridotta) |
| E3.2 (firma) | E3.1 e disponibilità del provider/credenziali di firma |
| 1.0 | E1-E4, C4.2 e checklist release; firma e pubblicazione seguono la strategia autonoma, con eventuali limiti di provider/credenziali esplicitati |

### 6.3 Porte di rilascio

| Release | Gate (tutto vero prima di proporla) |
|---|---|
| **Alpha 0.1** (M4) | B1.6 fatta; CI verde sullo SHA esatto; dry-run release verificato (pacchetti, checksum, SBOM); lifecycle Android nightly verde; checklist di prova completata per le piattaforme effettivamente qualificabili; nessun gate di approvazione del proprietario |
| **Alpha 0.2** (M6) | B2.1, B3.1, B3.2, C5.1 fatte; nessuna anomalia nella settimana di gioco |
| **Beta 0.5** (M8) | C1.2, C2.1, B4.1 fatte; Hardcore escluso dal perimetro perché contrasta con la direzione di gioco facile |
| **0.6 - 0.9** (M9) | D1-D4 in ordine, ognuna con il suo gate; D4 con C3.1 o la sua variante ridotta |
| **1.0** (M11) | C4.2 con misure fisiche separate per Fenwick, villaggio e combattimento; E1-E4 completate o con limiti esterni esplicitati; pacchetti firmati dove provider e segreti sono disponibili; sito e distribuzione verificati; checklist completa su piattaforme/dispositivi disponibili |

**Valvole di portata** (roadmap, sezione 4), nell'ordine: protagonisti 6-8 a 1.1-1.3; minigiochi extra; meteo estremo; Dungeon di Gideon ridotto (C3.1); viaggio rapido con le carovane; seconda lingua; base a slot. L'implementatore le attiva soltanto quando servono a proteggere qualità o data di release.

## 7. Ciò che manca rispetto al piano originale

Questo elenco confronta le consegne dei documenti 06 (M0-M12) con lo stato reale. Non cambia il piano originale: lo rende verificabile.

| Milestone | Consegna del piano | Stato oggi | Dove |
|---|---|---|---|
| M0 | tag `v0.0.1` | non creato; sarà prodotto quando dry-run e gate della release candidata saranno superati | E3.1 |
| M2 | prova della perdita del contesto GL su Android | texture gestite e lifecycle test API 30/34 presenti; LifecycleTest manda l’Activity in background e la riprende, ma non forza né prova deterministicamente una perdita del contesto GL | C4.2 |
| M2 | rotazione Android senza perdita di stato; 60 FPS nello scenario di prestazione | lifecycle test API 30/34 e nightly #52 verdi sullo SHA 83c3e94; non equivale a test forzato di perdita GL né a 60 FPS su hardware | C4.2 |
| M2 | golden con tolleranza sulle tre piattaforme | suite raster e frame golden desktop presenti; confronto raster Android non documentato come gate equivalente | C4.2 |
| M4 | schermate dichiarative (ADR 0008) | rinviate fino alla 1.0: le schermate restano nel codice dei client per ADR 0014 | decisione architetturale fatta (B1.2) |
| M4 | tema "Finestra di sistema" | regole e valori descritti nella spec 15; il tema resta implementato nel codice dei client | B1.2 |
| M4 | cambio di lingua a caldo | scelta lingua presente; prova manuale di cambio durante una sessione ancora da registrare | checklist (B1.6) |
| M5 | streaming dei chunk con thread di lavoro | fatto: prefetch asincrono, consumo deterministico nel tick e ThreadSanitizer notturno | C4.1 |
| M5 | persistenza dei delta per chunk | non implementata; non necessaria per il modello attuale, salvo diversa decisione architetturale | G1 |
| M5 | prestazioni: tempo di generazione entro budget, 60 FPS | budget CI per chunk/tick verificati; due trace Android aggregati del 2 gennaio registrano mediane 121/120,5 FPS, ma non distinguono Fenwick, villaggio e combattimento richiesti dalla checklist | C4.2 |
| M6 | carri che si vedono viaggiare | fatto: viaggiatori in movimento e carro di Odo disegnato sui due client | B3.1 |
| M6 | paesani che vanno alla festa | fatto: condizioni di presenza e ospiti stagionali coperti dai vettori | B3.2 |
| M6 | scenario "una settimana di gioco senza anomalie" | fatto: scenario `week_of_play` e invarianti nel riferimento e nei due client | C5.1 |
| M6 | suite con i nomi del piano (`crafting_quality`, `economy_price`, `time_season`, `weather`) | mappatura generata in `docs/design/suites.md` | C5.1 |
| M7 | party da tre, abilità di coppia | gruppo di compagni selezionabili e colpo di coppia presenti; non è implementato un party simultaneo di tre membri | C2.1; differenza di portata documentata |
| M7 | controller per i comandi dei compagni | supporto controller Android presente; non è registrata una qualifica dedicata del controller fisico | E2.2 |
| M8 | difficoltà e Hardcore | difficoltà regolabile presente; Hardcore non implementato e non pianificato perché contrasta con la regola della facilità | G1 |
| M8 | alberi di abilità con doni e classi | sistema dei doni/talenti presente; classi sostituite dai doni secondo la decisione di progetto | G1 |
| M8 | affissi che si scelgono | fatto: prisma degli affissi e scelta deterministica tra offerte | C1.2 |
| M9 | altre storie per protagonista | fatto: otto storie laterali, una per protagonista | D1-D4 |
| M9 | modalità Dungeon di Gideon | fatto nella forma ridotta adottata nel progetto | C3.1 |
| M10 | modalità qualità; effetti visivi completi | livelli di qualità presenti; la rifinitura VFX e la verifica visiva restano parte del gate 1.0 | E1.1; roadmap M10 |
| M10 | log dei crash in locale | fatto: log locale e test su entrambi i client | E1.2 |
| M10 | rimappatura e editor del layout tattile | fatto: editor Android per i quattro pulsanti d'azione; tastiera desktop rimappabile | E2.1 |
| M10 | localizzazione revisionata; checklist di accessibilità | checklist e controlli automatici presenti; rilettura editoriale completa non certificata | E1.3 |
| M11 | pacchetti firmati; pagina di download; documentazione per i mod | documentazione mod fatta; pipeline di firma e sito GitHub Pages in preparazione, con credenziali/permessi come soli eventuali limiti esecutivi | E3.2, E4.2, E4.1 |

## 8. Scelte operative delegate all'implementatore

Questa sezione conserva le decisioni di progetto raccolte in G1, ma non richiede risposte o approvazioni. L'implementatore adotta autonomamente le raccomandazioni qui registrate, le traduce in modifiche e aggiorna la documentazione quando una scelta viene attuata. Se una parte dipende da credenziali o permessi non disponibili, prepara il percorso sicuro e prosegue il resto del lavoro.

| # | Ambito | Scelta operativa dell'implementatore |
|---|---|---|
| 1 | Pubblicare Alpha 0.1 (tag e pacchetti) | eseguire prima la pipeline in bozza e verificare CI, checksum, SBOM e checklist; creare la release pubblica solo quando i gate sono soddisfatti. Tempistica decisa dall'implementatore |
| 2 | Protezione del ramo `main` (oggi assente) | mantenere il flusso diretto su `main`; non attivare regole che obblighino rami o PR. Eventuali controlli devono consentire il push diretto autorizzato |
| 3 | Wiki del repository (oggi attiva) | disattivarla: la documentazione vive nel repository e nel sito generato |
| 4 | Merge commit (oggi consentito) | consentire soltanto squash merge; il lavoro ordinario non usa PR |
| 5 | Cancellazione dei rami dopo il merge (oggi spenta) | lasciare invariata: con il solo ramo `main` non servono rami da cancellare |
| 6 | Discussions (oggi spente) | mantenerle spente: issue e documentazione coprono il supporto |
| 7 | Alert di vulnerabilità e aggiornamenti di sicurezza di Dependabot (oggi spenti) | abilitarli; gli aggiornamenti continuano a essere valutati e integrati solo dopo i gate CI |
| 8 | Licenza dei contenuti CC BY-SA 4.0 | mantenere CC BY-SA 4.0 per contenuti e GPL-3.0-or-later per il codice; verificare la compatibilità delle dipendenze prima di ogni integrazione |
| 9 | Nome del gioco ("Aethermoor", provvisorio, `name_is_provisional` in `project.json`) | mantenere Aethermoor come nome di lavoro durante lo sviluppo; finalizzare il branding nel batch di release senza bloccare le feature |
| 10 | Classificazione PEGI 12 / Teen (proposta in `CONTRIBUTING.md`) | mantenere PEGI 12 / Teen come obiettivo prudenziale interno; non presentarlo come certificazione ufficiale in assenza di classificazione formale |
| 11 | Distribuzione | usare GitHub Releases e itch.io per la prima distribuzione; valutare Play Store, Flathub e Steam nelle fasi successive |
| 12 | Firma: SignPath per Windows, chiave Android | adottare SignPath per Windows quando il canale è configurabile; usare una keystore Android dedicata tramite GitHub Actions Secrets. Mai committare chiavi o password |
| 13 | Modalità Hardcore (M8) | non implementarla: contrasta con la direzione isekai in cui il protagonista è deliberatamente molto forte |
| 14 | Classi (M8) | i doni distintivi degli otto protagonisti sostituiscono le classi tradizionali |
| 15 | Delta dei chunk nel salvataggio (M5) | non implementarli ora: il mondo è rigenerato dal seme e i nodi raccolti hanno il proprio respawn (`docs/spec/08`); riaprire solo se una feature futura richiede modifiche persistenti del terreno |
| 16 | Musica e ambiente | mantenere musica e ambience disattivate per default; progettare autonomamente una nuova identità sonora solo quando il batch audio è prioritario e validabile |
| 17 | Validazione online (M12+) | mantenere il gioco rigorosamente offline; nessuna validazione remota nel client. Eventuali strumenti web restano separati e non necessari alla 1.0 |
| 18 | Valvole di portata (roadmap, sezione 4) | applicarle nell'ordine indicato soltanto quando servono a proteggere qualità o data di release; scelta e sequenza spettano all'implementatore |
| 19 | Forma del Dungeon di Gideon (C3.1) | **decisa il 24 novembre 2026: forma ridotta**, già realizzata nella PR #269 |

Tutte le decisioni sono raccolte in [progliodario/aethermoor#234](https://github.com/progliodario/aethermoor/issues/234).

## 9. Organizzazione su GitHub

**Milestone** (cinque, una per periodo):

| Milestone | Voci | Issue |
|---|---|---|
| A breve (B1-B4) | B1.1-B1.6, B2.1, B3.1, B3.2, B4.1, G1 | [progliodario/aethermoor#224](https://github.com/progliodario/aethermoor/issues/224)-[progliodario/aethermoor#234](https://github.com/progliodario/aethermoor/issues/234) |
| A medio (C1-C6): Alpha 0.2 e Beta 0.5 | C1.1-C1.2, C2.1, C3.1, C4.1, C4.2, C5.1, C6.1 | [progliodario/aethermoor#235](https://github.com/progliodario/aethermoor/issues/235)-[progliodario/aethermoor#242](https://github.com/progliodario/aethermoor/issues/242) |
| Contenuti (D1-D4): 0.6-0.9 (chiusa il 24 novembre 2026: tutte le voci fatte) | D1-D4 | [progliodario/aethermoor#243](https://github.com/progliodario/aethermoor/issues/243)-[progliodario/aethermoor#246](https://github.com/progliodario/aethermoor/issues/246) |
| Verso la 1.0 (E1-E4) | E1.1-E1.3, E2.1-E2.2, E3.1-E3.2, E4.1-E4.2 | [progliodario/aethermoor#247](https://github.com/progliodario/aethermoor/issues/247)-[progliodario/aethermoor#255](https://github.com/progliodario/aethermoor/issues/255) |
| Dopo la 1.0 (F) | F1 | [progliodario/aethermoor#256](https://github.com/progliodario/aethermoor/issues/256) |

**Label**: quelle che esistono già (`type:*`, `area:*`, `priority:*`, `blocked`, `needs-design`, `accessibility`) e la label storica `owner-decision`. Quest'ultima identifica dipendenze registrate prima della delega totale e non autorizza a fermare il lavoro: le voci vengono rivalutate e rese operative dall'implementatore. Il sorgente è `.github/labels.json`.

**Ciclo di una voce**: la issue nasce con la voce; il lavoro viene committato direttamente su `main`; dopo che CI e criteri di accettazione sono verificati, la issue viene aggiornata e chiusa esplicitamente; la milestone mostra l'avanzamento.

**Progetto**: non è stata creata una board di GitHub Projects. Le milestone GitHub bastano per il backlog attuale; l’implementatore potrà aggiungere una board solo se riduce concretamente il costo di coordinamento.

## 10. Rischi del programma

| Rischio | Come si gestisce |
|---|---|
| Nessun compilatore qui: una build può rompersi solo in CI | passi piccoli, un file alla volta; un commit con CI rossa non è considerato completato; si corregge direttamente su `main` con un commit successivo |
| Le impressioni di gioco non sono misurabili dai test headless | feedback manuale facoltativo; regole, valori e risultati automatici restano documentati nei dati e nelle specifiche |
| Suono e prestazioni fisiche non sono verificabili da CI | il suono resta spento; le misure su hardware si registrano con la checklist release (C4.2), senza sostituirle con metriche emulator/JVM |
| Allargare lo scope: troppe voci in un batch | un batch porta al massimo quattro voci piccole, o una voce grande con le sue dipendenze |
| Contenuti: il tono lo decido io, e può non piacere | i contenuti sono dati e testi, quindi si cambiano senza toccare il codice; la guida al tono (`docs/design/`) è la misura |
| Il threading (C4.1) può rompere il determinismo | il punto di consegna è fisso; i vettori `chunk_window` e `worldgen_chunks` lo verificano in entrambi i client |
| Divergenza fra UI e prestazioni dei client | ogni modifica di interfaccia o rendering Android attiva anche `ci-desktop`: build, test e frame smoke su Windows e Linux; si adatta la stessa intenzione alle regole desktop senza copiare i controlli touch |
| Costo della CI | il test strumentato su emulatore (C4.2) gira di notte, mai su ogni PR |

## 11. Come si aggiorna questo documento

- **A ogni batch su `main`:** ogni voce fatta resta qui con una nota **"Fatto"** sotto la sua descrizione (la data e ciò che differisce dal progetto) e cambia stato nella [sezione 0](#0-stato-delle-voci) (con il commit di riferimento); si toglie da [06, sezione 8.4](06-roadmap-rischi-backlog.md#84-che-cosa-resta-da-fare-in-ordine) e si aggiunge alla sezione giusta di [06, sezione 8.3](06-roadmap-rischi-backlog.md#83-che-cosa-è-stato-fatto-per-area); si verificano e si aggiornano esplicitamente le issue; si rigenerano i fatti (`tools/make_facts.py`); il CHANGELOG si aggiorna. Niente rami temporanei o PR ordinarie.
- **Quando cambia una scelta operativa:** l’implementatore aggiorna la sezione 8, il checkpoint di continuità e la issue pertinente; la delega permanente resta valida.
- **Ogni tre batch:** si rilegge la sezione 7 (ciò che manca) e si corregge.
- **Quando un'ipotesi di questo documento si rivela falsa** (un file che non c'è, un numero che non torna): si corregge qui e nel documento che la contiene, nello stesso batch su `main`.
