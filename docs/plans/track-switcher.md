# Plan: Weichensteller-Block (Track Switcher)

Stand: 2026-11-29 · Branch `feature/track_switcher` · Nur Plan, noch kein Code.

## Ziel

Ein Block „Weichensteller“, der wie die BÜ-Steuerung oder Creates Bahnhof/Signal per Rechtsklick an ein
Gleis gebunden und dann frei im Umkreis platziert wird. Er stellt die dahinterliegende Weiche:

| Redstone-Stärke | Fahrweg |
|---|---|
| 0 | geradeaus |
| 1 | erster abzweigender Weg (links) |
| 2 | zweiter abzweigender Weg (rechts) |
| 3+ | weitere Wege, falls die Weiche so viele hat |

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
ohne den Rückweg, nur Kanten, für die `stammkante.canTravelTo(kante)` gilt. Sortiert nach Winkel zur
Fahrtrichtung (dieselbe Rechnung wie `TravellingPoint.steer`):

- Index 0 = der geradeste Ausgang,
- danach die übrigen von links nach rechts.

Redstone-Stärke `n` wählt Index `n`. Ist `n` größer als die Zahl der Ausgänge, bleibt die Weiche wie sie
ist (kein Wrap-around, keine Überraschung).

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
- Kein GUI, kein Zahnrad-Menü. Optional später: Goggle-Anzeige „Stellung: links“.
- Darstellung auf dem Gleis: vorerst Creates Standard-Ziel-Overlay des Gleispunkts. Eigene Pfeil-Overlays
  erst, wenn Mikko Texturen macht (siehe Texturen-Plan).

### 5. CC:Tweaked-Peripheral (optional)

- Nur wenn `ModList.get().isLoaded("computercraft")`; CC:Tweaked als `compileOnly`-API-Abhängigkeit, damit
  die Mod ohne CC weiter läuft. Registrierung über `RegisterCapabilitiesEvent` mit
  `PeripheralCapability`, Klasse in eigenem Paket `compat.cc`, das nur bei geladenem CC angefasst wird.
- Peripheral-Typ `track_switch`, Methoden (alle `@LuaFunction`, Stellen auf dem Server-Thread):
  - `getExitCount()` → Anzahl der Wege
  - `getState()` → aktueller Index (0 = gerade)
  - `setState(n)` → stellt Weg `n`, gibt `true`/`false` zurück
- Redstone und Computer: **letzte Änderung gewinnt.** Ein Computer überschreibt die Stellung, bis sich das
  Redstone-Signal das nächste Mal ändert. Kein Sperr-Modus (YAGNI).

Lua-Beispiel:

```lua
local weiche = peripheral.wrap("left")
print(weiche.getExitCount())  -- z. B. 2
weiche.setState(1)            -- abbiegen
```

## Risiken / offene Fragen

1. **Umstellen unter einem fahrenden Fahrplanzug.** Der Zug hat seinen Pfad schon berechnet. Stellt man
   die Weiche danach um, fährt er physisch den gestellten Weg (Mixin 1), sein Pfad passt dann nicht mehr.
   Was Create dann macht (neu planen oder Ziel verwerfen), muss ein Ingame-Test zeigen. Falls es schlecht
   aussieht, kleinste Lösung: Weiche nicht umstellen, solange ein Zug im Signalabschnitt des Gleispunkts ist.
2. **Mixin-Ziele können sich mit Create-Updates ändern.** Zwei kleine Wrap-Stellen halten das Risiko klein;
   `create_version_range` ggf. auf getestete Versionen eingrenzen.
3. **Mehr als 3 Wege:** Create erlaubt mehrere Kurven aus einem Knoten; die Sortierung oben kommt mit
   beliebig vielen Ausgängen zurecht. Ob man ingame wirklich 4+ Ausgänge sinnvoll baut, ist offen.
4. **Bauen in der Cloud geht nicht** (Proxy blockiert die Maven-Server), Build und Test also lokal.
   Für CC:Tweaked kommt `maven.squiddev.cc` als Repository dazu.

## TODOs und Definition of Done

1. `TrackSwitchPoint` (EdgePointType, Speichern des Ausgangs) → DoD: Gleispunkt lässt sich setzen und
   überlebt Neustart.
2. Ausgänge ordnen + Redstone-Stellung im Block-Entity → DoD: Goggle/Log zeigt bei 0/1/2 den richtigen
   Weg.
3. Mixins in `TravellingPoint.travel` und `Navigation.search` → DoD: handgesteuerter Zug ohne Lenken und
   Fahrplanzug nehmen beide den gestellten Weg; stumpf befahren geht weiter; Signalabschnitte ändern sich
   beim Umstellen nicht.
4. Block, Item, Rezept (`tools/recipes.py`), Assets (`tools/generate_assets.py`), Übersetzungen →
   DoD: im Survival herstellbar, Generator meldet keine Fehler.
5. CC:Tweaked-Peripheral → DoD: Lua-Beispiel oben funktioniert; ohne CC startet die Mod ohne Fehler.
6. README-Abschnitt „Weichensteller“ → DoD: Redstone-Tabelle und Lua-Methoden dokumentiert.
