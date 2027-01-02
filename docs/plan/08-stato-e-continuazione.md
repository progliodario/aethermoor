# Stato corrente e continuazione — Aethermoor

> **Aggiornato:** 2 gennaio 2027, dopo la qualificazione CI del refactoring del mixer audio.
> **Scopo:** checkpoint operativo unico per riprendere il lavoro. Questo documento non sostituisce le verifiche live: a ogni sessione si riconciliano SHA, workflow, PR, issue, release e branch con GitHub prima di modificare il repository.

## 1. Checkpoint di codice verificato

https://github.com/progliodario/aethermoor

- **Branch di lavoro:** main; sviluppo ordinario direttamente su main, senza branch temporanei e senza PR ordinarie.
- **Ultimo checkpoint funzionale verificato:** commit [d2af3c2a3b144d82c1485f676bee93a3f10a3b05](https://github.com/progliodario/aethermoor/commit/d2af3c2a3b144d82c1485f676bee93a3f10a3b05).
- **Versione di progetto:** 0.0.1; nessuna release pubblica presente al checkpoint.
- Il commit che sincronizza questa documentazione è un discendente documentale del checkpoint funzionale. Dopo ogni aggiornamento si deve verificare il nuovo HEAD e le relative CI; non descrivere d2af3c2 come HEAD se GitHub mostra un commit successivo.

### CI sullo SHA esatto d2af3c2

Tutti e tre i workflow sono **completed / success** sullo stesso SHA:

| Workflow | Run | Risultato e contenuto |
|---|---:|---|
| Android | [#737](https://github.com/progliodario/aethermoor/actions/runs/53337236696) | Test JVM/conformance, test prestazionale, APK debug, ktlint e Detekt verdi; report non filtrato disponibile nell’artefatto kotlin-style |
| Desktop | [#719](https://github.com/progliodario/aethermoor/actions/runs/53337236560) | Windows MSVC e Linux GCC verdi, inclusi build, test e smoke-frame |
| Dati | [#732](https://github.com/progliodario/aethermoor/actions/runs/53337236336) | Validazione dati, tool e controlli di conformità verdi |

Android #737 ha prodotto anche l’artefatto aethermoor-debug-apk (non firmato per distribuzione) e i report JVM. L’APK di debug non è un pacchetto release firmato.

**Nightly:** l’ultima esecuzione osservata è [#52](https://github.com/progliodario/aethermoor/actions/runs/53283494807), verde sullo SHA 83c3e94 (2 gennaio 2027). Copre emulatori Android API 30/34 e ThreadSanitizer dello streaming desktop. È un checkpoint distinto e precedente a d2af3c2; prima del rilascio va eseguita una nightly sul codice candidato più recente.

## 2. Ultima modifica verificata

Commit d2af3c2, refactor(android): split audio mixer sample passes.

In SoundBoard.kt, mixLoop delega il mix per campione a:
- mixVoices: effetti sonori e cursori delle voci;
- mixAmbience: rampe di volume e avanzamento dei loop;
- mixMusic: crossfade, layer e posizione delle tracce.

Sono stati preservati ordine di somma, rampa per campione, selezione del layer musicale, rimozione delle voci terminate e scrittura del buffer. La modifica non riattiva musica o ambience. Tutti i workflow pertinenti sono verdi sul commit esatto.

## 3. Detekt: stato verificato

La baseline attuale del checkpoint è **21 fingerprint**:

| Regola | Fingerprint |
|---|---:|
| CyclomaticComplexMethod | 12 |
| NestedBlockDepth | 8 |
| LoopWithTooManyJumpStatements | 1 |
| **Totale** | **21** |

Android #737 ha pubblicato detekt-unfiltered.txt. Il report conferma che la firma originale SoundBoard.mixLoop non esiste più e che mixVoices, mixAmbience e mixMusic non aggiungono finding. La rimozione della sola voce corrispondente dalla baseline porta il conteggio da 22 a 21. Non aggiungere soppressioni o nuove fingerprint per mantenere verde la CI: ogni rimozione deve essere dimostrata dal report non filtrato del run Android sullo SHA esatto.

Le aree residue sono:
- AethermoorGame.kt: render/draw, disegno mappa e pannelli, input storia e cicli;
- Music.kt e Synth.kt: generazione delle voci e dei suoni;
- Raster.kt: parsing dei path e calcolo coverage;
- World.kt: tick della simulazione;
- Movement.kt: risoluzione delle collisioni.

**Direzione:** ridurre uno o pochi casi per batch, scegliendo estrazioni a basso rischio. Il debito Detekt non deve assorbire tutte le sessioni: alternarlo con lavoro concreto di prodotto, QA e distribuzione.

Issue di tracciamento: [#224](https://github.com/progliodario/aethermoor/issues/224).

## 4. Priorità operative successive

1. **Detekt B1.1, in modo incrementale.** Continuare da 21 verso zero; mantenere i test e non cambiare semantica, ordine deterministico, frame timing o output.
2. **Prova reale della pipeline E3.1.** Eseguire gh workflow run release.yml; scaricare release-files; ispezionare ZIP Windows, TAR Linux, APK debug, SPDX SBOM e SHA256SUMS; eseguire sha256sum -c SHA256SUMS. Il dry-run non pubblica una release.
3. **Sito GitHub Pages E4.2.** GitHub Pages è il sito documentale canonico, costruito da docs/. GitHub Releases resta il canale canonico dei pacchetti; itch.io è secondario. Verificare menu, link relativi, contenuti IT/EN e download.
4. **Firma E3.2.** Preparare integrazione SignPath per Windows e keystore Android tramite GitHub Actions Secrets. L’unico limite ammesso è l’assenza effettiva di provider, account o credenziali; chiavi e password non entrano mai in Git.
5. **Qualificazione tecnica pre-release** ([issue #305](https://github.com/progliodario/aethermoor/issues/305)). Ripetere nightly sul candidato; aggiungere o dimostrare un test che provochi davvero la perdita del contesto GL (l’attuale lifecycle test manda l’app in background e la riprende, ma non garantisce che il contesto sia stato perso); aggiungere etichette di scena alla diagnostica e acquisire misure Android separate per Fenwick, villaggio e combattimento.
6. **Audio C6.1, differito.** Effetti sonori consentiti; musica e ambience restano disattivate per default. Non riattivare il vecchio mix. Una nuova palette è un lavoro autonomo e non blocca Alpha 0.1.

## 5. Cosa sappiamo delle prestazioni e cosa manca

I due archivi Android del 2 gennaio 2027 registrati in [docs/design/performance.md](../design/performance.md) riportano:
- portrait/high: 55 finestre, 115/121/122 FPS min/mediana/max;
- landscape/normal: 58 finestre, 110/120,5/122 FPS;
- zero job texture falliti; massimo job raster CPU 8,76 s in high e 2,19 s in normal.

I job raster sono lavori CPU in background, non tempi di upload OpenGL né tempi di frame. Le richieste respinte rappresentano backpressure del limite di otto lavori, non errori di texture. I trace non indicano la zona in cui si trovava il giocatore: **non** assegnare questi valori a Fenwick, villaggi o combattimenti.

Restano quindi qualificazioni pre-release:
- FPS/frame time distinti nelle tre scene;
- prove per ciascun profilo qualità su dispositivo reale;
- verifica effettiva di perdita e ricostruzione del contesto GL.

I test CI, emulatori e benchmark JVM non sostituiscono queste prove fisiche.

## 6. Audio, gameplay e invarianti

- Musica e ambience: bus musicale a zero e ambience.regions vuoto. Non riattivarli senza una nuova identità sonora qualificata.
- Combattimento: deve restare facile e spettacolare; non introdurre una difficoltà forzata per bilanciare.
- Progetto single-player/offline: niente rete, telemetria o segreti nel repository.
- Parità: ogni nuova regola va verificata in riferimento Python, vettori, desktop C++ e Android Kotlin; testi in italiano e inglese.
- Generati: mai modificare a mano catalogo, facts, vettori, report di parità o altre uscite generate; modificare la sorgente e rigenerare.

## 7. Stato GitHub da riconciliare a ogni sessione

Al momento dell’ultimo controllo live:
- una PR aperta: [#302](https://github.com/progliodario/aethermoor/pull/302), Dependabot per androidx.core:core-ktx 1.20.0; non unirla senza ricontrollare compatibilità con il catalogo Gradle/AGP/compileSdk del repository;
- issue operative rilevanti: [#224](https://github.com/progliodario/aethermoor/issues/224) (Detekt), [#305](https://github.com/progliodario/aethermoor/issues/305) (qualificazione Android: perdita GL e misure per scena), [#242](https://github.com/progliodario/aethermoor/issues/242) (audio differito), [#253](https://github.com/progliodario/aethermoor/issues/253) (firma, provider/segreti), [#255](https://github.com/progliodario/aethermoor/issues/255) (GitHub Pages), [#252](https://github.com/progliodario/aethermoor/issues/252) (pipeline release, implementata; dry-run ancora da eseguire);
- nessuna release pubblica nel controllo effettuato.

Verificare sempre lo stato attuale; questo elenco è un checkpoint datato, non una cache da considerare eterna.

## 8. Procedura obbligatoria per riprendere

1. Leggere CLAUDE.md, questo documento e la guida di continuazione.
2. Leggere git log -10, confermare main, branch e working tree; confrontare il vero HEAD con lo SHA del checkpoint.
3. Leggere PR e issue aperte e gli ultimi workflow. Per ogni run, controllare che head_sha coincida con il commit che si sta qualificando; non sommare successi provenienti da SHA diversi.
4. Se si cambia codice Kotlin, scaricare l’artefatto kotlin-style e leggere detekt-unfiltered.txt prima di rimuovere fingerprint.
5. Scegliere autonomamente il prossimo batch dalla sezione 4 e dalla roadmap 8.4. Dichiarare brevemente i file previsti, poi implementare su main.
6. Eseguire generatori e controlli pertinenti, Conventional Commit con DCO, aggiornare changelog, roadmap, programma, issue e questa pagina.
7. Verificare tutte le CI pertinenti sul nuovo SHA. Aggiornare questo checkpoint distinguendo il codice qualificato dalle modifiche documentali successive.

## 9. Regole per non perdere il filo

- Un test verde prova soltanto ciò che esegue: CI desktop non è playtest desktop, emulatore non è telefono reale, JVM performance non è FPS Android.
- Non dichiarare una build, un test, un artefatto, un ascolto audio o una prova fisica senza averlo eseguito e visto.
- Nessuna approvazione ordinaria è richiesta al proprietario: le decisioni tecniche e creative sono delegate. Segnalare soltanto limiti materiali di hardware, provider, segreti o permessi.
- Non lasciare che la manutenzione del codice sostituisca indefinitamente la realizzazione, la verifica e la distribuzione del gioco.