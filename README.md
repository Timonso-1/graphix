# Graphix

Funktionsplotter in Kotlin mit Compose Desktop. Gleichungen wie `y = x^2`, `x = 3` oder `x^2 + y^2 = 25` eintippen, Graph ansehen, Nullstellen, Schnittpunkte und Ableitungen berechnen lassen. Moderne Oberfläche mit Hell- und Dunkelmodus.

## Starten

```bash
./gradlew run      # App starten
./gradlew test     # Tests ausführen
./gradlew packageMsi   # Windows-Installer bauen
```

## Funktionen

**Version 1**
- Funktion eintippen, z. B. `x^2 - 4`, der Graph erscheint sofort
- Koordinatensystem mit Achsen, Gitter und Beschriftung
- Fehlermeldungen mit Position, z. B. „Zeichen 7: Klammer nicht geschlossen“
- Lücken und Polstellen werden korrekt dargestellt (`1/x`, `sqrt(x)`)

**Version 2**
- Mausrad: zoomen (um die Mausposition), Ziehen: verschieben
- Mehrere Gleichungen (f, g, h …) mit eigener Farbe, Klick auf den Farbpunkt blendet aus
- Maus über dem Graph zeigt den Punkt `(x | y)`

**Version 3**
- Nullstellen und Schnittpunkte werden berechnet und markiert
- Wertetabelle (von, bis, Schritt) für alle sichtbaren Funktionen
- Ableitung wird symbolisch berechnet, vereinfacht und gestrichelt gezeichnet
- Funktionen `sqrt`, `abs`, `sin`, `cos`, `tan`, `ln`, `log`, `exp` und Konstanten `pi`, `e`
- Gleichungen mit `x =`, allgemeine Gleichungen und Ungleichungen
- Hell- und Dunkelmodus

## Eingabe

| Eingabe | Bedeutung |
|---|---|
| `y = 2x + 1`, `f(x) = 2x + 1`, `2x + 1` | Funktion von x |
| `y = 3` | Waagerechte |
| `x = 3` | Senkrechte |
| `x = y^2 - 4` | Kurve als Funktion von y |
| `x^2 + y^2 = 25` | allgemeine Gleichung (Kreis, Ellipse, Hyperbel …) |
| `y > x^2`, `y <= 2x`, `x^2 + y^2 < 9` | Ungleichung, Bereich wird eingefärbt (bei `<`/`>` gestrichelter Rand) |
| `2x`, `3(x+1)` | implizite Multiplikation |
| `x^2`, `x²` | Potenz, `-x^2` ist `-(x^2)`, `2^3^2` ist `2^(3^2)` |
| `1,5x` | Komma oder Punkt als Dezimaltrenner |

## Aufbau

```
src/main/kotlin/dev/timonso/graphix/
├── Main.kt                 Fenster öffnen
├── parser/
│   ├── Token.kt            Token-Typen, ParseException
│   ├── Lexer.kt            Text → Tokens
│   ├── Expr.kt             Ausdrucksbaum (sealed interface) + eval()
│   ├── Parser.kt           Tokens → Ausdrucksbaum (rekursiver Abstieg)
│   ├── Equation.kt         Gleichungen: y = …, x = …, implizit, Ungleichungen
│   └── Printer.kt          Ausdrucksbaum → Text
├── math/
│   ├── Simplify.kt         Vereinfachen (x*1 → x, x + x → 2x …)
│   ├── Derivative.kt       Symbolische Ableitung
│   ├── Analysis.kt         Nullstellen, Schnittpunkte, Wertetabelle
│   ├── ImplicitCurve.kt    Marching Squares für Kurven wie x^2 + y^2 = 25
│   └── NumberFormat.kt     Zahlen deutsch formatieren
└── ui/
    ├── App.kt              Layout: Seitenleiste, Zeichenfläche, schwebende Knöpfe
    ├── Theme.kt            Farben hell/dunkel
    ├── Components.kt       Eigene Bausteine: Pill-Buttons, Chips, Segmented Control …
    ├── PlotState.kt        Zustand der App
    ├── Viewport.kt         Sichtbereich, Umrechnung Welt ↔ Pixel
    ├── PlotCanvas.kt       Zeichnen, Zoom, Verschieben, Hover
    ├── FunctionPanel.kt    Tab „Gleichungen“ (Karten, Beispiele, Punkte)
    └── ValueTablePanel.kt  Tab „Wertetabelle“
```

Der Weg einer Eingabe:

```
"y = 2x^2 - 4"  →  Lexer  →  Gleichung  →  Ausdrucksbaum  →  eval(x) für jede Pixelspalte  →  Linie
                                          ↓
                                    derivative() → simplify() → toText()
```

`parser/` und `math/` hängen nicht von der Oberfläche ab und sind komplett durch Tests abgedeckt.
