# Specifiche dell'interfaccia utente

Area `UI`. Ultimo assegnato: SPEC-UI-02. Il primo numero dell'area resta alla specifica recuperata delle barre di sistema, da scrivere (matrice di progetto, CSCI-UI «tutto schermo»).

### SPEC-UI-02 · Pannello del lettore e pannello della coda

Requisiti: PB-017, PB-048
Baseline: f7df53c5
Stato: proposta

Scopo: sostituire la libreria abbandonata AndroidSlidingUpPanel con un componente basato su `BottomSheetBehavior` di Material Components, conservando il comportamento: il mini lettore in fondo che, toccato o trascinato, apre il lettore a tutto schermo; nel lettore «card» e «flat», la coda che sale sopra il lettore.

Struttura:
- `app/src/main/java/com/poupa/vinylmusicplayer/views/SlidingPanelLayout.java`: il contenitore; stessa interfaccia usata dal codice con la libreria (stati, ascoltatori, altezza del pannello chiuso, tocco abilitato, area che non trascina, colore di copertura), così chi lo usa cambia solo il nome del tipo;
- `app/src/main/res/values/attrs_sliding_panel.xml`: gli attributi XML (`panelHeight`, `shadowHeight`, `overlay`, `fadeColor`);
- `app/src/main/res/layout/sliding_music_panel_layout.xml`, `app/src/main/res/layout/fragment_card_player.xml`, `app/src/main/res/layout-land/fragment_card_player.xml`, `app/src/main/res/layout/fragment_flat_player.xml`: i due livelli di pannello;
- `app/src/main/java/com/poupa/vinylmusicplayer/ui/activities/base/AbsSlidingMusicPanelActivity.java`, `app/src/main/java/com/poupa/vinylmusicplayer/ui/fragments/player/card/CardPlayerFragment.java`, `app/src/main/java/com/poupa/vinylmusicplayer/ui/fragments/player/flat/FlatPlayerFragment.java`: chi apre, chiude e ascolta i pannelli.

Interfacce:
- XML: due figli, il contenuto e il pannello, nell'ordine; `panelHeight` è l'altezza visibile a pannello chiuso (0 = nascosto in fondo); `overlay` falso accorcia il contenuto dell'altezza del pannello chiuso (il mini lettore non copre l'ultima riga degli elenchi); `fadeColor` copre il contenuto mentre il pannello sale; `shadowHeight` è l'elevazione del pannello;
- codice: `setPanelState(EXPANDED | COLLAPSED)`, `getPanelState()`, `setPanelHeight(int)`, `getPanelHeight()`, `addPanelSlideListener`/`removePanelSlideListener` (`onPanelSlide(panel, 0..1)`, `onPanelStateChanged(panel, prima, dopo)`), `setTouchEnabled(boolean)`, `setAntiDragView(View)`, `getCoveredFadeColor()`.

Dipendenze: usa `CoordinatorLayout` e `BottomSheetBehavior` di Material Components; è usato dalle attività con il mini lettore e dai due lettori.

Comportamento:
- **Stati.** `EXPANDED` e `COLLAPSED` corrispondono agli stati del foglio; trascinamento e assestamento sono `DRAGGING`; `ANCHORED` e `HIDDEN` non si producono più (il codice che li trattava resta innocuo). Il foglio non si nasconde mai da sé: a pannello vuoto l'altezza 0 lo tiene fuori dallo schermo.
- **Scorrimento.** `onPanelSlide` riceve la frazione d'apertura fra 0 (chiuso) e 1 (aperto), come prima: il codice esistente sfuma mini lettore, barra di stato e barra di navigazione. Una vista di copertura nel colore `fadeColor` copre il contenuto con opacità pari alla frazione; toccarla chiude il pannello.
- **Area che non trascina.** Un tocco che comincia sull'area indicata da `setAntiDragView` non trascina il pannello: il foglio è reso non trascinabile dal tocco iniziale al rilascio. Così la coda del lettore «card»/«flat» si scorre senza chiudere il lettore, e l'area della copertina del lettore si scorre di lato.
- **Elenchi nel pannello.** `BottomSheetBehavior` riconosce da sé il primo elenco scorrevole del foglio e lo lascia scorrere prima di muovere il foglio; il pannello della coda è un foglio dentro il foglio del lettore, ciascuno con il suo contenitore, quindi lo scorrimento della coda non arriva al foglio del lettore.
- **Tocco disabilitato.** `setTouchEnabled(false)` rende il foglio non trascinabile (lo usa lo scorrimento laterale per togliere un brano dalla coda); il valore torna dopo un tocco sull'area che non trascina.
- **Margini di sistema.** Il contenitore sta dentro il contenuto dell'attività, che ha già i margini della barra di navigazione (PB-014): il foglio non li aggiunge di nuovo.

Limiti ed errori: le animazioni di apertura e chiusura sono quelle di `BottomSheetBehavior`, non identiche a quelle della libreria; la prova sul telefono è VER-010 (aprire, chiudere, trascinare, coda, Indietro, rotazione).

Verifica: VER-001, VER-010
Decisioni: DEC-015
