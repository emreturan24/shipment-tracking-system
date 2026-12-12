# Automated Parcel Sorting Center

> 🇹🇷 Türkçe sürüm: [README.tr.md](README.tr.md)

A desktop simulation of a parcel sorting hub, written in **Java** with a **Swing** GUI. Parcels are received at the counter and sorted automatically onto one of **7 regional lines** based on the recipient's city. Fragile parcels go to a dedicated **fragile line**. Each line is then dispatched by truck, and the parcels are delivered. An animated conveyor belt shows the whole process as it happens.

Built as an Object-Oriented Programming course project. It covers the core OOP principles and event-driven GUI programming.

## Features

- **Parcel intake.** A form for sender, recipient and parcel details with input validation. The price updates as you type, and the form shows which sorting line the parcel will go to.
- **Four parcel types**, each with its own pricing:
  - **Standard:** `50 + max(weight, volumetric weight) × 12`
  - **Express:** standard price × 1.5 + 40. Express parcels are sorted first.
  - **Fragile:** standard price + 25 for packaging + 2% insurance on the declared value. They go to the fragile line.
  - **Cold chain:** standard price + 60 for cooling, + 40 more if stored below 0 °C. Storage temperature must be between -30 and 15 °C. Sorted right after express parcels.
- **Animated sorting belt.** Parcels move along a conveyor and drop into the chute for their region. If a line is at capacity, the parcel turns red and goes to the waiting area. Clicking a line shows its contents and lets you dispatch it, with a truck animation.
- **Parcel list.** A table you can search as you type, filter by status or region, and sort by any column. Actions: details, sort, deliver and cancel.
- **Tracking history.** Every status change is recorded with a timestamp: *Received → Sorted → Dispatched → Delivered*.
- **Dashboard.** Status counters, total revenue, a fill-level bar for each line, and a donut chart of parcel types. The report can be exported to a text file.
- **Saved data.** Parcels are stored in `veri/kargolar.csv` and every operation is appended to an activity log. Corrupted rows are skipped with a warning rather than crashing the app.
- **Keyboard first.** Shortcuts are provided for every common action (see below).
- **Console mode.** The same backend can also be run from a text-based menu.

## Getting Started

**Requirements:** JDK 11 or newer.

On Windows, double-click `calistir.bat`. Otherwise:

```bash
javac -encoding UTF-8 -d out src/kargo/Main.java src/kargo/*/*.java
java -cp out kargo.Main          # GUI
java -cp out kargo.Main konsol   # console menu
```

**Quick demo:** use **İşlemler → Örnek Kargolar Ekle** (*Operations → Add Sample Parcels*, `Ctrl+N`), then press **F5** to start the sorting animation.

## Keyboard Shortcuts

| Where | Key | Action |
|---|---|---|
| Global | `Ctrl+S` / `Ctrl+R` | Save / reload from disk |
| | `Ctrl+E` | Export the report |
| | `Ctrl+N` | Add 20 sample parcels |
| | `Ctrl+1…4` | Switch tabs |
| | `F5` | Start sorting |
| | `F1` | Shortcut help |
| Intake form | `Enter` / `Esc` | Submit / clear |
| Sorting belt | `Space` | Pause / resume |
| | `↑` / `↓` | Speed up / slow down |
| | `B` | Start sorting |
| | `1…8` | Dispatch line *n* |
| Parcel list | `Enter` or double-click | Details |
| | `Delete` | Cancel parcel |

## Project Structure

```
src/kargo/
├── Main.java                 # entry point (GUI or console)
├── model/                    # domain
│   ├── Kargo.java            # abstract parcel
│   ├── StandartKargo.java    # standard parcel
│   ├── EkspresKargo.java     # express parcel
│   ├── KirilabilirKargo.java # fragile parcel
│   ├── SogukZincirKargo.java # cold-chain parcel
│   ├── KargoTuru.java        # enum: parcel types
│   ├── KargoFabrikasi.java   # factory: creates the right subclass
│   ├── Kisi.java             # sender / recipient
│   ├── Ucretlendirilebilir.java  # interface: pricing
│   ├── Izlenebilir.java          # interface: tracking
│   ├── Bolge.java            # enum: 7 regions → 81 cities
│   └── KargoDurumu.java      # enum: parcel status
├── servis/
│   ├── AyristirmaMerkezi.java    # business logic (sorting center)
│   └── AyristirmaHatti.java      # sorting line with capacity and priority queue
├── depo/
│   └── DosyaYoneticisi.java      # CSV persistence and activity log
├── istisna/                  # custom exception hierarchy
│   ├── KargoException.java
│   ├── GecersizKargoException.java
│   ├── KargoBulunamadiException.java
│   └── HatDoluException.java
└── ui/                       # Swing GUI
    ├── AnaPencere.java           # main window, menus, window events
    ├── KargoKabulPaneli.java     # intake form
    ├── AyristirmaBandiPaneli.java# animated conveyor belt
    ├── KargoListePaneli.java     # parcel table
    ├── RaporPaneli.java          # dashboard
    ├── SaatPaneli.java           # analog and digital clock
    ├── RenkliButon.java          # flat button with hover effect
    ├── Tema.java                 # colors and fonts
    └── Yenilenebilir.java        # interface for refreshable panels
```

The GUI only talks to `AyristirmaMerkezi`, so the business logic does not depend on any particular interface. The console and the Swing UI share the same backend.

UML and use case diagrams are in the [project document](docs/PROJE_DOKUMANI.md) (Turkish, also as [PDF](docs/PROJE_DOKUMANI.pdf)).

## OOP Concepts Demonstrated

| Concept | Where |
|---|---|
| Classes (5+) | 29 classes, interfaces and enums |
| Data storage | `ArrayList` for parcels and lines, CSV file through `DosyaYoneticisi` |
| Constructors | Chained `this(...)` in `Kargo`, `super(...)` in its subclasses |
| Encapsulation | Private fields, setters that validate their input (phone, weight, city), read-only lists |
| Inheritance | `StandartKargo`, `EkspresKargo`, `KirilabilirKargo` and `SogukZincirKargo` extend `Kargo`; the custom exceptions extend `KargoException` |
| Overloading | `kargoKabul(...)` ×3, `listele(...)` ×5, `KargoFabrikasi.olustur(...)` ×2, `ayristir(Kargo / String)`, `ucretHesapla()` / `ucretHesapla(discount)` |
| Overriding | `ucretHesapla`, `getKargoTuru`, `oncelik`, `ozelHatGerekli`, `toString`, `equals`, `hashCode` |
| Abstract class | `Kargo` |
| Interfaces | `Ucretlendirilebilir`, `Izlenebilir`, `Yenilenebilir` |
| Polymorphism | Revenue is computed over a `List<Kargo>`. Parcels are sorted by `oncelik()`, and `ozelHatGerekli()` picks the line. |
| Exception handling | Custom exception hierarchy, `try-catch`, `try-with-resources`, skipping of corrupted rows |

## Event-Driven Programming (Swing)

| Topic | Where |
|---|---|
| `ActionEvent`, `e.getSource()` with `==` | `AnaPencere.actionPerformed` and the button listeners in the list and belt panels |
| Frame as its own listener | `AnaPencere extends JFrame implements ActionListener` |
| Inner class listeners | `ButonDinleyicisi`, `AnimasyonDinleyicisi`, `TuvalFareDinleyicisi`, `PencereDinleyicisi`, … |
| Anonymous inner classes and lambdas | `MouseAdapter` in `RenkliButon`, the logo drawn as an anonymous `Icon`, `e -> refresh()` |
| `WindowListener` | Loads data when the window opens and asks whether to save on close |
| `MouseListener` / `MouseMotionListener` | Hover highlight, click to inspect a line, drag the legend |
| `KeyListener`, `getKeyChar`, `getKeyCode`, `VK_` constants | Fields that accept digits only, Enter/Esc, belt controls, Delete in the table |
| `javax.swing.Timer` | 30 ms animation loop for the belt, parcels and trucks; 1 s tick for the clock |

## License

Released for educational purposes.
