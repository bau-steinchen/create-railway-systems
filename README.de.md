# Create: Railway Systems

[English](README.md) | **Deutsch**

Ein Addon für [Create](https://github.com/Creators-of-Create/Create), das moderne Bahnsysteme in Minecraft bringt. Den Anfang machen **deutsche Lichtsignale** (H/V, Ks und Sh) mit Zusatzsignalen (Zs1, Zs2, Zs2v, Zs3, Zs3v, Zs6, Zs7, Zs8), die den Zustand der Create-Zugsignale vorbildgerecht anzeigen, sowie **Straßenampeln** mit einstellbarem Ausleger und programmierbarem Steuergerät.

## Voraussetzungen

| | Version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.215 oder neuer |
| Create | 6.0.9 oder neuer |

## Installation

1. NeoForge für Minecraft 1.21.1 installieren.
2. Create (NeoForge 1.21.1) in den `mods`-Ordner legen.
3. `create_railway_systems-<version>.jar` in den `mods`-Ordner legen.

## Inhalt (v0.1.0)

### Deutsche H/V- und Sh-Lichtsignale

| Block | Signalbegriffe |
|---|---|
| H/V-Lichthauptsignal | Hp0 (Halt), Hp1 (Fahrt), Hp2 (Langsamfahrt) |
| H/V-Lichtvorsignal | Vr0 (Halt erwarten), Vr1 (Fahrt erwarten), Vr2 (Langsamfahrt erwarten) |
| H/V-Hauptsignal mit Vorsignal am Mast | Hp + Vr, Vorsignal dunkel bei Hp0 |
| Lichtsperrsignal (Zwergsignal) | Sh0 (Halt! Fahrverbot), Sh1 (Fahrverbot aufgehoben) |
| Signalmast | Standardmast: zwei Platten mit Sprossen dazwischen |
| Leichter Signalmast | Schlanker Mast: ein einzelner Stab |
| Gittermast | Breiter, quadratischer Gittermast: Eckstiele mit diagonalen Streben |

### Deutsche H/V-Formsignale

| Block | Signalbegriffe |
|---|---|
| Formhauptsignal (einflügelig) | Hp0 (Flügel waagerecht), Hp1 (Flügel 45° schräg nach oben) |
| Formhauptsignal (zweiflügelig) | Hp0 (Oberflügel waagerecht, Unterflügel hängt senkrecht am Mast), Hp1 und Hp2 (beide Flügel 45° schräg nach oben; nachts an der Laterne zu unterscheiden) |

Die Flügel schwenken weich in die neue Stellung und ragen über den Block hinaus; die Hitbox bleibt in den Blöcken des Signals. Nachts zeigt eine Laterne Rot (Hp0), Grün (Hp1) oder Grün über Gelb (Hp2). Formsignale sind drei Blöcke hoch und haben noch keine Zusatzanzeiger.

### Deutsche Ks-Signale

| Block | Signalbegriffe |
|---|---|
| Ks-Hauptsignal | Hp0 (Halt), Ks1 (Fahrt), optional mit Zs3 |
| Ks-Vorsignal | Ks1, Ks1 blinkend mit Zs3v, Ks2 (Halt erwarten), mit Ne 2-Tafel |
| Ks-Mehrabschnittssignal | Hp0, Ks1, Ks1 blinkend mit Zs3v, Ks2, optional mit Zs3 |

### Zusatzsignale an Hauptsignalen

| Zusatzsignal | Aussehen | Wann es leuchtet |
|---|---|---|
| Zs1 Ersatzsignal | H/V: drei weiße Lichter in A-Form, Ks: weißes Blinklicht | Signal zeigt Halt und bekommt Redstone |
| Zs7 Vorsichtsignal | drei gelbe Lichter in V-Form | Signal zeigt Halt und bekommt Redstone |
| Zs8 Gegengleis-Ersatzsignal | weiße schräge Lichtpunktreihe, blinkend (im Kasten des Zs6) | Signal zeigt Halt und bekommt Redstone |
| Zs2 Richtungsanzeiger | weißer Buchstabe A–Z | Signal zeigt Fahrt und bekommt Redstone |
| Zs2v Richtungsvoranzeiger | gelber Buchstabe am Vorsignal | angekündigtes Hauptsignal zeigt seinen Zs2 |
| Zs6 Gegengleisanzeiger | weiße schräge Lichtpunktreihe | Signal zeigt Fahrt |
| Kennlicht | weißes Licht oben links im Schirm | Signal ist abgeschaltet, alle anderen Lichter sind dunkel |

Zs1/Zs7/Zs8 sind rein optisch: Create-Züge fahren weiterhin nicht an einem Halt zeigenden Signal vorbei. Ein Signal kann sowohl ein Ersatzsignal als auch einen Zs2 tragen: Dasselbe Redstone-Signal lässt bei Halt das Ersatzsignal, bei Fahrt den Zs2 leuchten.

Zs2v gibt es am H/V-Vorsignal, am H/V-Kombisignal, am Ks-Vorsignal und am Ks-Mehrabschnittssignal.

Alle Blöcke stehen im Kreativ-Tab **Create: Railway Systems**.

### Benutzung

1. Ein Create-Signal wie gewohnt an die Strecke setzen.
2. Mit dem Signal in der Hand **Rechtsklick auf das Create-Signal**. Das Signal ist jetzt gebunden, das Create-Signal wird hervorgehoben.
3. Das Signal platzieren. Es darf höchstens 32 Blöcke vom Create-Signal entfernt stehen (Server-Config `signalLinkRange`).
4. **Schleichen + Rechtsklick** löscht eine Bindung, bevor das Signal platziert ist.

Ohne Bindung lässt sich ein Signal nicht platzieren.

### Aufstellung

- **Frei stehend:** Das Signal steht auf einem Mast. Mit Signalmast-Blöcken darunter wird es beliebig hoch.
- **An der Wand:** Gegen einen festen Block dahinter gesetzt (z. B. Tunnel- oder Brückenwand), rückt der Signalkopf an die hintere Blockkante und sitzt flach auf der Wand, ohne Mast und Ausleger.
- **Am Signalmast:** Gegen einen der drei Signalmast-Blöcke gesetzt, sitzt der Kopf ebenfalls bündig an der Kante seines eigenen Blocks, ohne eigenen Mast, und zwei kurze Halterstangen reichen bis an die Mastoberfläche. Zwei Blöcke hohe Signale brauchen hinter beiden Hälften einen Mastblock. So trägt eine Mastsäule Signale an mehreren Seiten und in beliebiger Höhe. Masten drehen sich in 16 Stufen zu 22,5°: Beim Platzieren richten sie sich nach der Blickrichtung aus, jeder Klick mit dem Schraubenschlüssel dreht sie eine Stufe weiter. Ein Signal am Mast dreht sich mit, um die Mastmitte zur nächstgelegenen Mastseite; Signale woanders behalten ihre gewohnte Ausrichtung. Masten aus Welten vor dieser Version stehen wieder in Grundstellung.
- **Seitlicher Ausleger:** Gegen einen festen Block links oder rechts gesetzt, bleibt das Signal mittig und bekommt einen waagerechten Ausleger zu diesem Block.
- Wird der tragende Block entfernt, steht das Signal wieder auf seinem eigenen Mast; wird ein Mast durch einen festen Block ersetzt, sitzt es flach an der Wand.
- **Hauptsignale sind zwei Blöcke hoch:** H/V-Hauptsignal, H/V-Hauptsignal mit Vorsignal am Mast, Ks-Hauptsignal und Ks-Mehrabschnittssignal. Über dem Platzierungsort muss ein Block frei sein. Wird eine Hälfte abgebaut, verschwindet auch die andere. Bindung, Schraubenschlüssel und Aufnehmen funktionieren an beiden Hälften. Formhauptsignale sind drei Blöcke hoch und brauchen zwei freie Blöcke darüber. Vorsignale und das Lichtsperrsignal sind einen Block hoch.
- **Lichtsperrsignal:** Auf dem Boden oder einem festen Block steht es auf einem kleinen Fuß. Steht darunter ein Signalmast, sitzt es ohne Fuß direkt auf dem Mast.
- Der Schirm zeigt beim Platzieren immer zum Spieler.

### Ausstattung einstellen

H/V-Hauptsignale, H/V-Kombisignale, Ks-Hauptsignale und Ks-Mehrabschnittssignale haben an den **Seiten der unteren Hälfte** vier Create-Wertefelder, zwei je Seite. So bleiben sie auch bei Wandmontage erreichbar. Mit dem **Schraubenschlüssel** auf ein Feld zielen, Rechtsklick gedrückt halten und auswählen:

| | rechte Seite | linke Seite |
|---|---|---|
| **oben** | Ersatzsignal: keins, Zs1, Zs7 oder Zs8 | Zs2-Buchstabe: keiner oder A–Z |
| **unten** | Gegengleisanzeiger: keiner oder Zs6 | Betrieb: in Betrieb oder abgeschaltet (Kennlicht) |

Links und rechts gelten von vorn gesehen. Ein Rechtsklick mit dem Schraubenschlüssel außerhalb der Felder stellt wie bisher Hp2 (H/V) bzw. Zs3 (Ks) ein. Redstone für Zs1/Zs7/Zs8 und Zs2 kann an der oberen oder unteren Hälfte anliegen, z. B. als Hebel, Redstone-Block oder Redstone-Staub direkt neben dem Signal.

**Eingebaute Funkverbindung:** Die zwei Blöcke hohen Signale haben an der linken Seite der **oberen Hälfte** (von vorn gesehen) zwei Frequenzfelder wie ein Create-Redstone-Link. Mit einem Gegenstand in der Hand auf ein Feld rechtsklicken setzt die Frequenz. Sendet ein Redstone-Link auf derselben Frequenz, wirkt das wie Redstone am Signal. Ein zusätzlicher Redstone-Link-Block am Signal ist nicht nötig.

### Signallogik

- **H/V-Hauptsignal:** Create-Signal rot → Hp0, grün/gelb → Hp1. Create kennt keine Geschwindigkeiten. Mit dem **Create-Schraubenschlüssel** schaltest du deshalb zwischen Hp1 und Hp2 um.
- **Formhauptsignal:** Logik wie beim H/V-Hauptsignal. Nur das zweiflügelige kann Hp2 zeigen (Vorwahl per Schraubenschlüssel); beim einflügeligen dreht der Schraubenschlüssel das Signal.
- **H/V-Vorsignal:** Wird an das Create-Signal des **angekündigten** Hauptsignals gebunden und steht im Bremswegabstand davor. Gibt das Hauptsignal dort eine Geschwindigkeit vor (Hp2 oder Ks-Zs3), zeigt es Vr2.
- **H/V-Hauptsignal mit Vorsignal am Mast:** Der Hauptsignalteil arbeitet wie das H/V-Hauptsignal. Der Vorsignalteil kündigt automatisch die Signale am Ende des Blockabschnitts an. Gibt es durch Weichen mehrere Folgesignale, erwartet es nur Fahrt, wenn alle Fahrt zeigen, sonst Vr0. Zeigt das eigene Hauptsignal Hp0, ist das Vorsignal dunkel.
- **Lichtsperrsignal:** Create-Signal rot → Sh0, grün/gelb → Sh1.
- **Ks-Hauptsignal:** Create-Signal rot → Hp0, grün/gelb → Ks1. Mit dem **Schraubenschlüssel** wird der Geschwindigkeitsanzeiger **Zs3** eingestellt (aus, 10–90 km/h). Er leuchtet, solange das Signal Fahrt zeigt.
- **Ks-Vorsignal:** Wird wie das H/V-Vorsignal an das Create-Signal des angekündigten Hauptsignals gebunden. Hält das Hauptsignal → Ks2. Gibt es dort eine Geschwindigkeit vor (Zs3 oder H/V-Hp2) → Ks1 blinkt und der **Zs3v** zeigt sie an. Sonst Ks1.
- **Ks-Mehrabschnittssignal:** Eigenes Create-Signal rot → Hp0. Sonst kündigt es wie das H/V-Kombisignal automatisch die Folgesignale an: Ks2, Ks1 blinkend mit Zs3v oder Ks1. Zusätzlich lässt sich ein eigener Zs3 einstellen.
- **Zs2v:** Vorsignale kündigen den Buchstaben an, den der Zs2 des nächsten Hauptsignals gerade zeigt. Führen mehrere Folgesignale unterschiedliche Buchstaben, bleibt der Zs2v dunkel.
- **Systemübergreifend:** H/V- und Ks-Signale kündigen sich gegenseitig an. Ein H/V-Hp2 gilt als 40 km/h, ein Ks-Zs3 lässt H/V-Vorsignale Vr2 zeigen. Bei mehreren Folgesignalen wird die niedrigste Geschwindigkeit angekündigt.

### Straßenampeln

| Block / Item | Beschreibung |
|---|---|
| Ampelmast mit Ausleger | Peitschenmast mit Bogen und Ausleger über die Fahrbahn, Kfz-Signalgeber (Rot, Gelb, Grün) am Auslegerende und optional am Mast. Höhe und Ausladung einstellbar |
| Zebrastreifen-Mast mit Leuchte | Gleicher Mast mit einer Zebrastreifenleuchte über der Fahrbahn (beidseitig Zeichen 350, darunter der Strahler, wie in Hamburg) und einem flachen Zeichen 350 vorn und hinten am Mast. Höhe, Ausladung und Schildhöhe einstellbar; die Leuchte schaltet ein eingebauter Funkempfänger (Redstone Link) |
| Fußgängerampel | Rot/Grün mit Sinnbild. Signalmasten darunter setzen, um sie höher zu stellen, oder per Rechtsklick an den Schaft eines Ampel- oder Zebrastreifen-Mastes bauen |
| Ampel-Steuergerät | Schaltschrank, der die verbundenen Ampeln nach einem Signalzeitenplan schaltet |
| Ampel-Programmierer | Werkzeug zum Verbinden von Ampeln mit einem Steuergerät |

**Ampelmast aufstellen**

1. Den Ampelmast in die Hand nehmen und **in die Luft klicken**. Im Menü Masthöhe (3–12), Ausladung (2–16), Seite des Auslegers, den Signalgeber am Mast und dessen Höhe (in Viertelblöcken) einstellen. Eine Skizze zeigt die Bauform und die Durchfahrtshöhe.
2. Auf einen Block zielen: Ein Umriss zeigt Mast, Ausleger und Signalgeber (rot, wenn der Platz für den Mast fehlt). **Rechtsklick** platziert den Mast mit dieser Bauform. Die Signalgeber zeigen zum Spieler, der Ausleger aus seiner Sicht nach links bzw. rechts.
3. Nachträglich ändern: **Schraubenschlüssel** auf den Mast öffnet dasselbe Menü.

Der senkrechte Mast besteht aus Blöcken (Kollision, anklickbar). Bogen (Radius 2,5 Blöcke, bei sehr kurzem Ausleger kleiner), Ausleger und Signalgeber werden nur gezeichnet und haben keine Kollision. Abbauen eines beliebigen Mastteils baut den ganzen Mast ab.

**Zebrastreifen-Mast:** Aufstellen und Ändern wie beim Ampelmast; statt der Ampel am Mast stellt das Menü die Höhe des Schildes am Mast ein. Im Mastfuß steckt ein Redstone-Link-Empfänger, seine beiden Frequenzfelder sitzen hinten am Fuß. Solange auf der Frequenz ein Redstone-Signal ankommt, leuchtet die Zebrastreifenleuchte.

**Fußgängerampel am Mast:** Mit der Fußgängerampel einen Block des Schafts eines Ampel- oder Zebrastreifen-Mastes rechtsklicken. Sie wird an der angeklickten Seite angebaut (Klick von oben oder unten: zum Spieler hin). Sie ist eine eigene Ampel und wird wie eine freistehende Fußgängerampel durch Anklicken mit dem Steuergerät verbunden. Schraubenschlüssel + Schleichen nimmt sie wieder ab; beim Abbau des Mastes droppt sie ebenfalls.

**Züge anhalten:** Wie die Eisenbahnsignale lässt sich eine Ampel vor dem Platzieren per Rechtsklick an ein Create-Signal binden, z. B. auf einer Strecke aus Phantom-Gleisen für Straßenfahrzeuge. Zeigt die Ampel Rot, Rot-Gelb oder Gelb, hält sie dieses Create-Signal geschlossen, und Züge halten davor. Ohne Bindung zeigt die Ampel nur an.

**Ampeln verbinden**

1. Mit dem Ampel-Programmierer das Steuergerät rechtsklicken.
2. Nacheinander die Ampeln rechtsklicken (beim Mast geht jedes Mastteil). Jede Ampel kommt in die erste Gruppe ihrer Art (Kfz bzw. Fußgänger). Gibt es noch keine, wird eine angelegt. Nochmaliges Anklicken trennt die Ampel wieder.
3. In die Luft klicken beendet das Verbinden.

Solange ein Steuergerät ausgewählt ist, sind es und alle verbundenen Ampeln umrandet, farbig nach Signalgruppe.

**Signalzeitenplan** (Rechtsklick auf das Steuergerät)

- **Zeitenplan:** Umlaufzeit, Gelbzeit, Rot-Gelb-Zeit und Zwischenzeit. Je Signalgruppe ein Name, die Art (Kfz/Fuß) und das Grünfenster („Grün ab … bis“, in Sekunden). Ein Fenster darf über das Umlaufende hinausreichen. Gelb nach dem Grün und Rot-Gelb davor setzt das Steuergerät bei Kfz-Gruppen selbst ein, Fußgänger springen von Grün direkt auf Rot. Der Zeitbalken zeigt den Ablauf: Linksklick setzt den Grünbeginn, Rechtsklick das Grünende. Umschalt-Klick auf −/+ ändert um 5.
- **Konflikte:** Matrix der feindlichen Gruppen, die nie gleichzeitig Grün haben dürfen. Überschneiden sich deren Grünzeiten oder liegen sie näher als die Zwischenzeit beieinander, zeigt das Menü eine Warnung.
- **Ampeln:** Alle verbundenen Ampeln mit Position. Die Gruppe wechselt per Klick (Umschalt-Klick rückwärts), „Trennen“ entfernt die Ampel.

Änderungen gelten mit **Speichern**. **Redstone** am Steuergerät schaltet auf Nachtbetrieb: Kfz-Ampeln blinken gelb, Fußgängerampeln sind aus, gebundene Create-Signale bleiben frei.

**Kopplung mit dem Bahnübergang:** Im Steuergerät steckt ein Redstone-Link-Empfänger, seine beiden Frequenzfelder sitzen hinten. Dieselbe Frequenz wie die Bahnübergangs-Steuerung einstellen. Schaltet der Bahnübergang ein, zeigen Kfz-Gruppen, die gerade Grün haben, für die Gelbzeit Gelb und dann Rot; alle anderen Gruppen und die Fußgängerampeln zeigen Rot, gebundene Create-Signale halten. Der Umlauf läuft dabei weiter. Schaltet der Bahnübergang aus, folgen die Ampeln wieder dem Plan; eine Kfz-Gruppe, deren Grün gerade läuft, zeigt zuerst Rot-Gelb. Der Bahnübergang geht vor dem Nachtbetrieb.

Beispiel Kreuzung, Umlauf 60 s: K1 (Hauptrichtung) Grün 0–25, K2 (Nebenrichtung) Grün 30–52, F1 (Fußgänger parallel zu K1) Grün 0–20. In der Matrix K1/K2 und K2/F1 als feindlich markieren.

### Bahnübergänge

| Block | Beschreibung |
|---|---|
| Andreaskreuz | Zeichen 201 auf einem kurzen Mast |
| Bahnübergangs-Lichtzeichen (Gelb/Rot) | Beim Einschalten 3 s Gelb, danach Dauerrot |
| Bahnübergangs-Blinklicht | Einzelnes rotes Licht, das im eingeschalteten Zustand blinkt |
| Bahnübergangs-Schranke | Antrieb mit rot-weißem Baum, der über die Straße schwenkt |
| Bahnübergangs-Steuerung | Schaltkasten, der herannahende Züge erkennt und den Bahnübergang schaltet |

Beide Lichter sitzen vor einer schwarzen Kontrastblende mit weißem Rand. Sie sind eingeschaltet, solange Redstone am Block anliegt oder ihre eingebaute Funkverbindung (Create Redstone Link, zwei Frequenzfelder hinten am Mast) ein Signal empfängt. Der Mast läuft durch den ganzen Block: Ein Andreaskreuz passt obendrauf, Signalmasten darunter.

**An Signalmasten:** Lichtzeichen, Blinklicht und Andreaskreuz lassen sich wie Lichtsignale gegen die Seite eines Signalmasts (Standard, leicht, Gitter) setzen. Sie hängen dann ohne eigenen Mast bündig davor, mit kurzen Halterstangen; mehrere übereinander am selben Mast gehen. Die Frequenzfelder der Lichter sitzen dann seitlich neben der Blende. Das geht nur an ungedrehten Masten (Maststufe 0, 4, 8, 12); an schräg gedrehten Masten wird frei aufgestellt. Wird der Mast abgebaut, steht der Block wieder auf eigenem Mast.

**Schranke:** Wird wie die Lichter geschaltet (Redstone oder Funkverbindung hinten am Gehäuse). Nach dem Einschalten wartet sie 5 s (Gelb- und Rotphase der Lichter) und senkt den Baum dann innerhalb von 6 s; beim Ausschalten hebt sie ihn sofort. Mit dem Schraubenschlüssel stellt das Wertefeld oben die Baumlänge ein (2–8 Blöcke), ein Klick auf die Vorderseite des Gehäuses setzt den Baum auf die andere Seite, jede andere Seite dreht die Schranke. Während sich der Baum senkt, schlägt das Läutewerk (abschaltbar mit `crossingBell` in der Server-Config). Der geschlossene Baum ist eine Absperrung: Spieler und Tiere kommen weder hindurch noch darüber; wer beim Schließen darunter steht, kann herauslaufen. Feste Blöcke im Schwenkbereich bleiben unberührt. Offen und während der Bewegung hat nur das Gehäuse eine Kollision.

**Automatische Zugerkennung:** Mit der Bahnübergangs-Steuerung das Gleis am Bahnübergang anklicken (wie beim Create-Gleisbeobachter) und den Kasten dann neben das Gleis setzen. Die Steuerung beobachtet das Gleis in beide Richtungen und schaltet ein, sobald ein Zug bei seiner aktuellen Geschwindigkeit den Bahnübergang innerhalb der Vorwarnzeit (Standard 20 s) erreichen würde oder ein Zug auf dem Bahnübergang steht. Ausgeschaltet wird 2 s, nachdem der letzte Wagen vorbei ist und kein weiterer Zug kommt. Ein Zug, der vor dem Bahnübergang hält (z. B. an einem Signal), gibt ihn wieder frei und schaltet ihn beim Anfahren erneut ein. Einmal eingeschaltet bleibt der Bahnübergang mindestens geschlossen, bis die Schranken unten sind, und ein Zug, der sich innerhalb von 100 Blöcken langsam nähert, hält ihn geschlossen.

**Richtungsfilter:** Mit dem Schraubenschlüssel schaltet das Wertefeld oben auf der Steuerung zwischen *beide Richtungen* und *nur in Pfeilrichtung* um. Mit Filter zeigt die Markierung auf dem Gleis einen Pfeil wie bei einem Create-Signal; nur Züge, die in diese Richtung fahren, schalten den Bahnübergang ein (z. B. bei zweigleisigen Strecken mit Richtungsbetrieb). Die Pfeilrichtung wird wie bei Create-Signalen beim Anklicken des Gleises festgelegt.

**Signale:** Mit dem Ampel-Programmierer die Steuerung anklicken, danach Create-Signale. Jeder Klick auf ein Signal schaltet weiter: *Deckungssignal* → *Straßensignal* → getrennt.
- **Deckungssignale** stehen am Gleis vor dem Bahnübergang. Sie zeigen vom Einschalten an Halt, bis der Bahnübergang gesichert ist (Schranken unten, etwa 11,5 s). Ein zu schneller Zug hält dort, statt in den sich schließenden Bahnübergang zu fahren. Die Vorwarnzeit sollte deshalb deutlich über 12 s liegen.
- **Straßensignale** sind Create-Signale auf einer Straße aus Phantom-Gleisen. Sie bleiben rot, solange der Bahnübergang geschlossen ist und bis die Schranken wieder oben sind; Straßenfahrzeuge warten so vor dem Bahnübergang.

Die Goggles zeigen den Zustand der Steuerung (offen, schließt, gesichert) und die gebundenen Signale.

Eingeschaltet sendet die Steuerung auf der Frequenz ihrer eingebauten Funkverbindung (Sender, zwei Felder hinten) und gibt Redstone aus. Lichter und Schranken des Bahnübergangs auf dieselbe Frequenz stellen, ebenso ein Ampel-Steuergerät in der Nähe (siehe Straßenampeln). Bei mehreren Gleisen je Gleis eine Steuerung auf derselben Frequenz setzen.

Verfolgt wird nur verbundenes Gleis, nie Kreuzungen mit anderen Gleisen: Fahrzeuge auf einer Straße aus Phantom-Gleisen, die die Bahn kreuzt, werden nicht erkannt. Vorwarnzeit und Suchweite (Standard 600 Blöcke) stehen in der Server-Config (`crossingWarningTime`, `crossingScanDistance`).

## Rezepte

Alles lässt sich im Survival an der Werkbank herstellen, überwiegend aus Create-Teilen. Das Rezeptbuch zeigt ein Rezept, sobald man eine seiner Schlüsselzutaten aufhebt (meist das erste Create-Teil); JEI/EMI zeigen alle Rezepte.

| Item | Hauptzutaten |
|---|---|
| Signalmast / leichter Signalmast / Gittermast (je 4) | Eisenbleche / Eisengitter |
| H/V-Haupt- und -Vorsignal | Create-Zugsignal, Elektronenröhre, Farbstoffe, Eisenbleche, Signalmast |
| Ks-Haupt- und -Vorsignal | wie H/V, mit Messingblech |
| H/V-Kombisignal, Ks-Mehrabschnittssignal | Hauptsignal + Vorsignal (formlos) |
| Sh-Sperrsignal | Create-Zugsignal, Elektronenröhre, weißer und roter Farbstoff, Eisenbleche |
| Formsignal (1-/2-flüglig) | Create-Zugsignal, Andesitlegierung, Eisenblech, Farbstoffe, Signalmast / einflügliges Signal + Eisenblech + Farbstoffe |
| Ampelmast, Fußgängerampel | Elektronenröhren, roter/gelber/grüner Farbstoff, Eisenbleche |
| Zebrastreifen-Mast | Elektronenröhre, Redstone-Link, blauer Farbstoff, Eisenbleche |
| Ampel-Steuergerät | Messinggehäuse, Elektronenröhre, Komparatoren, Redstone |
| Ampel-Programmierer | Elektronenröhre, Messingblech, Redstone |
| Andreaskreuz (2) | Eisenblech, roter und weißer Farbstoff, Stock |
| BÜ-Lichtzeichen / Blinklicht | Elektronenröhre(n), Farbstoffe, Eisenbleche, Redstone-Link |
| BÜ-Schranke | Andesitgehäuse, Zahnrad, Redstone-Link, Stock, Farbstoffe |
| BÜ-Steuerung | Create-Gleisbeobachter, Zuggehäuse, Redstone-Link |

Die genauen Muster stehen in [`tools/recipes.py`](tools/recipes.py).

### Rezepte ändern (im Quellcode)

Alle Rezepte sind in **`tools/recipes.py`** definiert. Die JSON-Dateien unter `src/main/resources/data/create_railway_systems/recipe/` und die Freischaltungen fürs Rezeptbuch unter `.../advancement/recipes/` werden daraus erzeugt. Nicht von Hand bearbeiten, der nächste Generatorlauf überschreibt sie.

1. Rezept in `tools/recipes.py` ändern.
2. `python tools/generate_assets.py` ausführen.
3. Neu bauen (`./gradlew build`) oder den Testclient neu starten. In einer laufenden Welt lädt auch `/reload` geänderte Rezepte.

**Format:**

```python
# geformt: bis zu 3 Zeilen mit bis zu 3 Zeichen, Leerzeichen = leeres Feld, ein Buchstabe je Zutat
shaped("hv_main_signal", ["RTG", "ISI", " M "],
       R=RED, T=TUBE, G=GREEN, I=IRON_SHEET, S=TRACK_SIGNAL, M="signal_mast"),

# formlos: Liste der Zutaten, eine Zutat doppelt eintragen = zweimal nötig
shapeless("hv_combined_signal", ["hv_main_signal", "hv_distant_signal"], unlock="hv_main_signal"),

# optional für beide: count = Anzahl hergestellter Items (Standard 1),
#                     unlock = Zutat, die das Rezept im Rezeptbuch freischaltet
shaped("signal_mast", ["I", "I", "I"], count=4, I=IRON_SHEET),
```

**Zutaten:**

| Schreibweise | Bedeutung | Beispiel |
|---|---|---|
| `namespace:item` | ein Item einer beliebigen Mod | `"create:electron_tube"`, `"minecraft:comparator"` |
| `#namespace:tag` | jedes Item mit diesem Tag | `"#c:dyes/red"`, `"#c:ingots/iron"` |
| `name` ohne Namespace | ein Item dieser Mod | `"signal_mast"` |

Häufige Zutaten sind oben in der Datei als Konstanten definiert (`TUBE`, `TRACK_SIGNAL`, `LINK`, `IRON_SHEET`, `BRASS_SHEET`, `RED` …). Eine Konstante zu ändern ändert jedes Rezept, das sie benutzt.

**Prüfungen:** Der Generator bricht mit einer Meldung ab, wenn ein Item der Mod kein oder mehr als ein Rezept hat, ein Buchstabe im Muster keine Zutat hat oder eine Zutat nicht benutzt wird, oder ein Muster größer als 3×3 ist bzw. unterschiedlich lange Zeilen hat. Beispiel:

```
Fehler in tools/recipes.py:
  signal_mast: Zeichen 'X' im Muster hat keine Zutat
  crossing_controller: kein Rezept
```

Neue Blöcke oder Items brauchen deshalb ein Rezept in `tools/recipes.py`, bevor der Generator durchläuft.

### Rezepte ohne Neubau ändern (Server, Modpacks)

Rezepte sind normale Datendateien, ein Datapack kann sie also ersetzen oder entfernen. Dazu in `<Welt>/datapacks/` einen Ordner anlegen, z. B. `bahn-rezepte/`:

```
bahn-rezepte/
  pack.mcmeta
  data/create_railway_systems/recipe/
    hv_main_signal.json      ersetzt das Rezept des H/V-Hauptsignals
    st_andrews_cross.json        entfernt das Rezept des Andreaskreuzes
```

`pack.mcmeta`:

```json
{ "pack": { "pack_format": 48, "description": "Eigene Bahn-Rezepte" } }
```

Ein Ersatz nutzt das normale Minecraft-Format; die erzeugten Dateien der Mod eignen sich als Vorlage:

```json
{
  "type": "minecraft:crafting_shaped",
  "category": "redstone",
  "pattern": ["RTG", " S "],
  "key": {
    "R": { "tag": "c:dyes/red" },
    "G": { "tag": "c:dyes/green" },
    "T": { "item": "create:electron_tube" },
    "S": { "item": "create:track_signal" }
  },
  "result": { "id": "create_railway_systems:hv_main_signal", "count": 1 }
}
```

Zum Entfernen enthält die Datei nur eine Bedingung, die nie erfüllt ist:

```json
{ "neoforge:conditions": [{ "type": "neoforge:false" }] }
```

Übernehmen mit `/reload`. KubeJS oder CraftTweaker gehen ebenfalls.

## Entwicklung

Benötigt JDK 21 und Python 3.10+ mit Pillow (`pip install pillow`).

```sh
./gradlew build                                # Jar nach build/libs/ (Windows: .\gradlew.bat build)
./gradlew runClient                            # Testclient starten
./gradlew runClient -PquickPlay=<Welt>         # Testclient direkt in eine Einzelspielerwelt starten
./gradlew runServer                            # Testserver starten
python tools/generate_assets.py                # Modelle, Blockstates, Texturen, Loot-Tables, Rezepte neu erzeugen
python tools/generate_assets.py --templates     # eingebaute Signale als Blockbench-Templates ausgeben
```

Blockstates, Modelle und Platzhalter-Texturen werden von `tools/generate_assets.py` erzeugt. Änderungen an der Geometrie gehören dort hinein (oder in ein Blockbench-Modell, siehe unten), nicht in die erzeugten JSON-Dateien. Der Generator löscht Modelle und Blockstates, die er nicht mehr erzeugt.

### Eigene Modelle mit Blockbench

Ein Signalkopf lässt sich in [Blockbench](https://www.blockbench.net/) gestalten. Das Skript erzeugt daraus alle Varianten: Signalbegriffe, Mast oder Wandausleger, bei hohen Signalen die untere/obere Hälfte und die Overlay-Anzeigen an den markierten Stellen.

1. `python tools/generate_assets.py --templates` ausführen. Die eingebauten Signale landen als `tools/models/templates/<block>.json` (nicht im Git, enthalten lokale Texturpfade).
2. Vorlage in der Blockbench-Desktop-App öffnen (*File → Open Model*), Projekttyp **Java Block/Item**. Unter Windows werden die Texturen direkt mitgeladen.
3. Modell bearbeiten und mit *File → Export → Export Block/Item Model* als `tools/models/<block>.json` speichern, z. B. `tools/models/ks_main_signal.json`. Der Dateiname muss genau der Blockname sein.
4. `python tools/generate_assets.py` ausführen und das Spiel starten.

Ohne Datei in `tools/models/` gilt die eingebaute Geometrie.

Die Signalmast-Blöcke ersetzen `tools/models/signal_mast.json`, `signal_mast_light.json` oder `signal_mast_lattice.json` genauso (ohne Lampen und Marker, alle Elemente werden gezeichnet). Signale ohne eigenen `mast` nutzen dann ebenfalls den Standardmast, alle 16 px wiederholt und auf ihre Höhe gekürzt. Wo ein Schirm oder Schild den Mast schneidet, fällt der Mast in dieser Höhe weg. Mastschild und Overlay-Kästen rücken vor den Mast. Die Wandausleger behalten ihre eingebaute Form.

**Namen der Elemente (oder ihrer Gruppe) steuern die Funktion:**

| Name | Bedeutung |
|---|---|
| `lamp_<name>` | Lampe. Ihre **Nordfläche** zeigt je nach Begriff die passende Lampentextur, an oder aus. Leuchten stellt das Skript ein. |
| `mast` | Nur sichtbar, wenn das Signal frei steht. Ohne `mast` kommt der eingebaute Mast. |
| `arm` | Nur Markierung: Höhe (y von–bis) der Halterstangen zum Signalmast und der seitlichen Ausleger, wird selbst nicht gezeichnet. |
| `base` | Nur Lichtsperrsignal: Fuß, wenn es nicht auf einem Signalmast steht. Auf dem Mast ersetzt ihn ein Maststummel bis zur Sockeloberkante. |
| `ident_light`, `zs1`, `zs7` | Nur Markierung: Lage der Lampen dieser Overlay-Anzeigen. Bei `zs1`/`zs7` ein Element je Lampe. |
| `zs2`, `zs2v`, `zs3`, `zs3v`, `zs6` | Nur Markierung: Kasten der Anzeige. Das Skript setzt Gehäuse und Zeichen davor ein; der Zs8 nutzt den Kasten des Zs6. |
| alles andere | Fester Signalkörper (Schirm, Schuten, Mastschild …) |

Eine angehängte Zahl ist erlaubt (`arm2`, `lamp_red2`, `zs12`), `mast_sign` zählt dagegen nicht als `mast`. Fehlt eine Markierung, sitzt die Anzeige an der Stelle des eingebauten Modells; das Skript weist darauf hin. Welche Anzeigen ein Signal hat, zeigt seine Vorlage.

**Lampennamen je Block:**

| Block | Lampen |
|---|---|
| `hv_main_signal` | `lamp_red`, `lamp_green`, `lamp_yellow` |
| `hv_distant_signal` | `lamp_y_bl`, `lamp_y_tr`, `lamp_g_bl`, `lamp_g_tr` (gelb/grün, unten links/oben rechts) |
| `hv_combined_signal` | beide Sätze oben |
| `sh_shunting_signal` | `lamp_r_l`, `lamp_r_r`, `lamp_w_bl`, `lamp_w_tr` |
| `ks_main_signal` | `lamp_red`, `lamp_green` |
| `ks_distant_signal` | `lamp_green`, `lamp_yellow` |
| `ks_multi_section_signal` | `lamp_red`, `lamp_green`, `lamp_yellow` |

**Regeln:**

- Der Schirm zeigt nach **Norden**. Die übrigen Richtungen dreht der Blockstate.
- Die Rückseite des Signalkopfs liegt bei z = 6,5 wie in den Vorlagen. An Wand oder Signalmast rückt der ganze Kopf samt Overlays um 9,5 px nach hinten an die Blockkante.
- Zwei Blöcke hohe Signale (H/V-Haupt-, H/V-Kombi-, Ks-Haupt- und Ks-Mehrabschnittssignal) werden in 0–32 px Höhe gebaut, die anderen in 0–16 px. Das Skript teilt hohe Modelle an y = 16. Gedrehte Elemente werden nicht geschnitten, sondern landen ganz in der Hälfte ihrer Mitte.
- Alle Koordinaten liegen zwischen −16 und 32. Gedreht wird nur um **eine** Achse in Schritten von 22,5° (−45 bis 45). Sonst bricht das Skript mit einer Meldung ab.
- Texturen liegen in `src/main/resources/assets/create_railway_systems/textures/block/` oder in `tools/models/textures/`. Von dort kopiert das Skript sie mit; das ersetzt auch Platzhalter wie `lamp_red.png`. Andere Texturpfade im Export werden auf den Dateinamen zurückgeführt.
- Texturvariablen mit eingebauten Namen (`mast`, `screen`, `lamp_red` …) gelten auch für die erzeugten Teile. Wer `mast` auf eine eigene Textur zeigen lässt, bekommt sie auch an den Wandauslegern.
- Modelle aus Blockbench werden mit `render_type: cutout` geschrieben, durchsichtige Pixel funktionieren also. Halbtransparenz geht nicht.
- Die `display`-Einstellungen aus Blockbench gelten für das Item.

### Struktur

```
src/main/java/de/bausteinchen/railwaysystems/
  RailwaySystems.java, Config.java     Einstieg und Server-Config
  registry/                            Blöcke, Items, Block-Entities, Kreativ-Tab
  signal/                              Gemeinsame Basis: Bindung, Block-Entity, Montage, Mast, Halten von Create-Signalen
  signal/hv/                           H/V- und Sh-Signale
  signal/ks/                           Ks-Signale
  traffic/                             Straßenampeln: Mast, Fußgängerampel, Steuergerät, Signalzeitenplan
  crossing/                            Bahnübergänge: Andreaskreuz, Lichter, Schranke, Steuerung, Zugerkennung
  network/                             Pakete der Menüs (Client -> Server)
  client/                              Overlay-Renderer für Supplementanzeigen, Ampel-Renderer, Menüs, Umrisse
tools/generate_assets.py               Asset-Generator
tools/recipes.py                       Werkbank-Rezepte (Eingabe für den Generator)
tools/models/                          Eigene Blockbench-Modelle und Texturen (optional)
```

## Geplant

- Bessere Texturen

## Lizenz

MIT
