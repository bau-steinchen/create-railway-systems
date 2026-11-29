# Plan: Weichensteller-Block (Track Switcher)

Stand: 2026-11-29 (überarbeitet) · Branch `feature/track_switcher` · Nur Plan, noch kein Code.

## Ziel

Ein Block „Weichensteller“, der wie die BÜ-Steuerung oder Creates Bahnhof/Signal per Rechtsklick an ein
Gleis gebunden und dann frei im Umkreis platziert wird. Er stellt die dahinterliegende Weiche:

| Redstone-Stärke | Fahrweg |
|---|---|
| 0 (kein Signal) | geradeaus |
| 1 bis 4 | 1. bis 4. Weg nach links |
| 5 bis 8 | 1. bis 4. Weg nach rechts |
| 9 bis 15 | keine Bedeutung, Weiche bleibt wie sie ist |

Die Belegung ist fest: 1 heißt immer „erster linker Weg“, auch wenn die Weiche nur nach rechts abzweigt.
„Erster“ ist der Weg, der am wenigsten von geradeaus abweicht; der zweite biegt stärker ab usw.

Zusätzlich ein CC:Tweaked-Peripheral, damit ein Computer die Weiche per `peripheral.wrap` stellen kann.

## Ergebnis der Prüfung: Ist das machbar?

**Ja, aber nur mit Mixins.** Create (geprüft: Branch `mc1.21.1/dev`, Stand 2026-11-17, passend zu Create
6.0.9) hat **keine stellbaren Weichen**. Eine „Weiche“ ist dort nur ein Gleisknoten (`TrackNode`) mit
mehreren Ausgängen. Welcher Ausgang genommen wird, entscheidet Create selbst:

- **Züge mit Fahrplan**: Die Wegsuche (`Navigation.search`) berechnet beim Losfahren einen Pfad,
  `Navigation.navigateOptions` folgt ihm an jedem Knoten.
- **Handgesteuerte Züge**: `TravellingPoint.steer` nimmt den Ausgang, der zur Lenkrichtung (A/D) passt;
  ohne Lenken den geradesten.

Es gibt keine API, um einen Ausgang zu sperren. Die einzige offizielle Stelle ist
`TrackEdgePoint.canNavigateVia(node)`, die wirkt aber nur auf die **Wegsuche**, nicht auf die echte
Fahrt; handgesteuerte Züge ignorieren sie. Damit allein kann man keine Weiche bauen.

Der gemeinsame Engpass ist `TrackEdge.canTravelTo(other)`: Sowohl die Fahrt (`TravellingPoint.travel`,
vorwärts und rückwärts) als auch die Wegsuche (`Navigation.search`) filtern damit die möglichen Ausgänge
eines Knotens. Genau dort setzen wir an.

### Alternativen (wenn wir keine Mixins wollen)

- **Create: Steam 'n' Rails** hat seit Jahren Weichen (`TrackSwitch`, Andesit- und Messing-Weiche, bis zu
  drei Wege: gerade, links, rechts). Sie arbeitet genauso: eigener Gleispunkt plus Mixins in Creates
  Gleisdaten. Das Original ist für 1.20.1; für 1.21.1/NeoForge gibt es inzwischen Portierungen
  ([CurseForge](https://www.curseforge.com/minecraft/mc-mods/steam-n-rails-neoforge),
  [Modrinth](https://modrinth.com/project/create-steam-n-rails-1.21.1)). Ob diese die Weichen schon
  enthalten, habe ich nicht geprüft.
- **Create: Track Switch Radio** ([CurseForge](https://www.curseforge.com/minecraft/mc-mods/create-track-switch-radio))
  ist ein Addon speziell für Weichen; Version und Funktionsumfang nicht geprüft.

Eine harte Abhängigkeit auf eine dieser Mods würde die eigene Weiche ersparen, macht unser Addon aber von
deren Update-Tempo abhängig. **Empfehlung:** eigene, kleine Umsetzung (siehe unten), weil wir dieselbe
Gleisbindung wie bei der BÜ-Steuerung schon haben und nur wenige Mixin-Punkte brauchen.

## Umsetzung (KISS)

### 1. Gleispunkt `TrackSwitchPoint`

- `extends SingleBlockEntityEdgePoint`, eigener `EdgePointType` „track_switch“, genau wie
  `LevelCrossingPoint`.
- Wird auf dem Gleis **vor** dem Weichenknoten gesetzt (Stammgleis). Die Blickrichtung beim Binden legt
  fest, welcher Knoten die Weiche ist (wie bei Signalen: Vorder- und Rückseite).
- Speichert nur den **gewählten Ausgang** als `TrackNodeLocation` des Zielknotens (nicht als Index), damit
  er ein Neuaufbauen des Gleisnetzes übersteht. Speichern/Laden über `write`/`read` des Gleispunkts
  (landet automatisch in Creates Railway-Speicherdaten) und Sync zum Client über das Netzwerk-Schreiben,
  das `SingleBlockEntityEdgePoint` schon mitbringt.

### 2. Ausgänge ordnen

Beim Stellen werden die Ausgänge des Weichenknotens frisch ermittelt: `graph.getConnectionsFrom(knoten)`,
ohne den Rückweg, nur Kanten, für die `stammkante.canTravelTo(kante)` gilt. Für jeden Ausgang wird der
seitliche Anteil der Richtung berechnet (dieselbe Rechnung wie `TravellingPoint.steer`: Kreuzprodukt mit
„oben“, Skalarprodukt mit der Ausgangsrichtung):

- der Ausgang mit dem kleinsten Betrag ist **geradeaus** (Stellung 0),
- negative Werte sind **links**, aufsteigend nach Betrag sortiert → Stellung 1, 2, 3, 4,
- positive Werte sind **rechts**, aufsteigend nach Betrag sortiert → Stellung 5, 6, 7, 8.

Gibt es zur gewünschten Stellung keinen Ausgang (z. B. 1 an einer reinen Rechtsweiche, oder 9 bis 15),
bleibt die Weiche wie sie ist. Kein Ausweichen auf einen anderen Weg, keine Überraschung.

Ausgangsbasis ist das gespeicherte Ziel als `TrackNodeLocation`; die Stellungsnummer wird nur zum
Anzeigen und für CC:Tweaked daraus zurückgerechnet.

### 3. Mixin: Weiche wirklich durchsetzen

Ein Mixin-Paket mit zwei Stellen, beide mit MixinExtras `@WrapOperation` um den Aufruf
`TrackEdge.canTravelTo` (MixinExtras ist in NeoForge enthalten):

1. `TravellingPoint.travel` (vorwärts und rückwärts): die echte Fahrt, gilt für Fahrplan- **und**
   Handbetrieb.
2. `Navigation.search`: die Wegsuche, damit Fahrplanzüge nur über die gestellte Richtung planen.

Logik: Liegt auf der Kante, von der der Zug kommt, ein `TrackSwitchPoint`, der zu diesem Knoten zeigt,
dann ist nur der gewählte Ausgang erlaubt. Sonst unverändert. Die Punkte einer Kante sind eine kurze
Liste, die Prüfung ist billig.

Bewusst **nicht** `TrackEdge.canTravelTo` selbst patchen: Das nutzt auch `SignalPropagator` für die
Signalabschnitte. Würden wir dort eingreifen, würden sich Signalabschnitte beim Umstellen ändern.

Sicherheitsregeln:

- Ist der gespeicherte Ausgang nicht (mehr) vorhanden, wird **nicht** gefiltert. Nie eine leere
  Ausgangsliste erzeugen, sonst bleibt der Zug als „blockiert“ stehen.
- Nur Züge, die aus dem Stammgleis kommen, sind betroffen. Aus einem Abzweig heraus („stumpf befahren“)
  fährt der Zug wie bisher ins Stammgleis.

### 4. Block `TrackSwitchBlock` + Block-Entity

- Gleiches Muster wie BÜ-Steuerung: `Block implements IBE<…>, IWrenchable`, Block-Entity mit
  `TrackTargetingBehaviour<TrackSwitchPoint>`, Item als `TrackTargetingBlockItem` mit
  `TrackSwitchPoint.TYPE`. Reichweite gibt Create vor: 16 Blöcke.
- `neighborChanged`: Redstone-Stärke lesen (`level.getBestNeighborSignal`), bei Änderung Weiche stellen.
- **Nur ein Weichensteller pro Weiche:** `TrackSwitchPoint.canCoexistWith` gibt für den eigenen Typ
  `false` zurück, dann lehnt Create das Binden eines zweiten Blocks an dieselbe Stelle ab.
- **Umstellsperre:** Solange ein Zug im Signalabschnitt des Gleispunkts ist (Gruppe über
  `SignalEdgeGroup` belegt) oder ein Zug den Gleispunkt gerade überfährt, wird ein Stellbefehl
  ignoriert. Der Redstone-Wert wird gemerkt und angewendet, sobald der Abschnitt frei ist (Prüfung im
  `tick` des Block-Entitys). Ohne diese Sperre würden die hinteren Drehgestelle eines Zuges, der gerade
  über die Weiche fährt, in den neuen Weg gezwungen, und der Zug zerreißt.
- **Stellung sichtbar machen ohne neue Texturen:**
  - Goggle-Anzeige (`IHaveGoggleInformation`): „Stellung: geradeaus / links 1 / rechts 2“, dazu „gesperrt“,
    wenn die Umstellsperre greift.
  - Komparator-Ausgang (`getAnalogOutputSignal`) = aktuelle Stellung 0 bis 8, damit man Redstone-Schaltungen
    verketten kann (z. B. Lampe im Stellwerk).
- Kein GUI, kein Zahnrad-Menü.
- Darstellung auf dem Gleis: vorerst Creates Standard-Ziel-Overlay des Gleispunkts. Eigene Pfeil-Overlays
  erst, wenn Mikko Texturen macht (siehe Texturen-Plan).

### 5. CC:Tweaked-Peripheral (optional)

- Nur wenn `ModList.get().isLoaded("computercraft")`; CC:Tweaked als `compileOnly`-API-Abhängigkeit, damit
  die Mod ohne CC weiter läuft. Registrierung über `RegisterCapabilitiesEvent` mit
  `PeripheralCapability`, Klasse in eigenem Paket `compat.cc`, das nur bei geladenem CC angefasst wird.
- Peripheral-Typ `track_switch`, Methoden (alle `@LuaFunction`, Stellen auf dem Server-Thread):
  - `getExits()` → Liste der vorhandenen Stellungen, z. B. `{0, 1, 5}`
  - `getState()` → aktuelle Stellung (0 = gerade, 1 bis 4 links, 5 bis 8 rechts)
  - `setState(n)` → stellt Stellung `n`; `false`, wenn es den Weg nicht gibt oder die Umstellsperre greift
  - `isLocked()` → `true`, solange ein Zug im Abschnitt ist
- Gleiche Belegung wie bei Redstone, damit man nur eine Tabelle lernen muss.
- Redstone und Computer: **letzte Änderung gewinnt.** Ein Computer überschreibt die Stellung, bis sich das
  Redstone-Signal das nächste Mal ändert. Kein Sperr-Modus (YAGNI).

Lua-Beispiel:

```lua
local weiche = peripheral.wrap("left")
print(textutils.serialize(weiche.getExits()))  -- z. B. {0, 1, 5}
if not weiche.isLocked() then
  weiche.setState(5)                            -- erster Weg nach rechts
end
```

## Risiken / offene Fragen

1. **Umstellen vor einem herannahenden Fahrplanzug.** Die Umstellsperre deckt nur Züge im Abschnitt ab.
   Ein Zug, der weiter weg ist, hat seinen Pfad aber schon berechnet. Stellt man die Weiche dann um, fährt
   er physisch den gestellten Weg, sein Pfad passt nicht mehr. Was Create dann macht (neu planen oder Ziel
   verwerfen), muss ein Ingame-Test zeigen.
2. **Mixin-Ziele können sich mit Create-Updates ändern.** Zwei kleine Wrap-Stellen halten das Risiko klein;
   `create_version_range` ggf. auf getestete Versionen eingrenzen.
3. **Mehr als 4 Wege pro Seite** werden nicht unterstützt (Stellungen 1 bis 4 und 5 bis 8). Weitere Wege
   sind dann nur geradeaus oder per Zugsteuerung erreichbar; in der Praxis baut man so etwas kaum.
4. **Bauen in der Cloud geht nicht** (Proxy blockiert die Maven-Server), Build und Test also lokal.
   Für CC:Tweaked kommt `maven.squiddev.cc` als Repository dazu.

## Später (nicht im ersten Schritt)

- **Kopplung an die Signale der Mod:** Steht die Weiche auf Abzweig, zeigt das zugehörige Hauptsignal Hp2
  bzw. Ks1 mit Zs3. Eigene Ausbaustufe, sobald die Weiche selbst funktioniert.
- Eigene Pfeil-Overlays auf dem Gleis, wenn die Texturen kommen.

## Testablauf (lokal, ingame)

Aufbau: eine Weiche mit geradeaus, zwei Wegen links und einem Weg rechts, Weichensteller mit Hebel bzw.
Redstone-Wählschalter, ein Hauptsignal vor der Weiche.

1. **Belegung:** Stärke 0, 1, 2, 5 stellen jeweils den richtigen Weg (Goggle prüfen); 3, 4, 6 bis 15 ändern
   nichts.
2. **Handbetrieb:** Zug ohne Lenken fährt in den gestellten Weg, auch bei Stellung 1 und 5.
3. **Fahrplanzug:** Ziel nur über den abzweigenden Weg erreichbar → Zug fährt nur los, wenn die Weiche
   passend steht; sonst meldet er „kein Pfad“.
4. **Stumpf befahren:** Aus jedem Abzweig fährt der Zug ohne Probleme ins Stammgleis, egal wie gestellt ist.
5. **Umstellsperre:** Während ein langer Zug über die Weiche fährt, Stellung ändern → nichts passiert, kein
   Zerreißen; nach Verlassen des Abschnitts stellt die Weiche um.
6. **Zweiter Weichensteller** an dieselbe Stelle → Binden wird abgelehnt.
7. **Komparator** zeigt die Stellung 0 bis 8 an.
8. **Neustart:** Stellung bleibt erhalten.
9. **CC:Tweaked:** Lua-Beispiel läuft; Mod startet auch ohne CC:Tweaked.
10. **Signalabschnitte:** Umstellen ändert die Signalabschnitte nicht (Signal vor der Weiche bleibt korrekt).

## TODOs und Definition of Done

1. `TrackSwitchPoint` (EdgePointType, Speichern des Ausgangs) → DoD: Gleispunkt lässt sich setzen und
   überlebt Neustart (Test 8).
2. Ausgänge ordnen, Redstone-Stellung, Umstellsperre, Goggle-Anzeige und Komparator im Block-Entity →
   DoD: Tests 1, 5, 6, 7 bestehen.
3. Mixins in `TravellingPoint.travel` und `Navigation.search` → DoD: handgesteuerter Zug ohne Lenken und
   Fahrplanzug nehmen beide den gestellten Weg (Tests 2 bis 4, 10).
4. Block, Item, Rezept (`tools/recipes.py`), Assets (`tools/generate_assets.py`), Übersetzungen →
   DoD: im Survival herstellbar, Generator meldet keine Fehler.
5. CC:Tweaked-Peripheral → DoD: Test 9.
6. README-Abschnitt „Weichensteller“ → DoD: Redstone-Tabelle und Lua-Methoden dokumentiert.
