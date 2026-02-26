# TRAVELLER: BALANCE OF POWER — SOLOMANI RIM
### A Mongoose Traveller v2 Strategic Grand Game

```
  ████████╗██████╗  █████╗ ██╗   ██╗███████╗██╗     ██╗     ███████╗██████╗
     ██╔══╝██╔══██╗██╔══██╗██║   ██║██╔════╝██║     ██║     ██╔════╝██╔══██╗
     ██║   ██████╔╝███████║██║   ██║█████╗  ██║     ██║     █████╗  ██████╔╝
     ██║   ██╔══██╗██╔══██║╚██╗ ██╔╝██╔══╝  ██║     ██║     ██╔══╝  ██╔══██╗
     ██║   ██║  ██║██║  ██║ ╚████╔╝ ███████╗███████╗███████╗███████╗██║  ██║
     ╚═╝   ╚═╝  ╚═╝╚═╝  ╚═╝  ╚═══╝  ╚══════╝╚══════╝╚══════╝╚══════╝╚═╝  ╚═╝

  B A L A N C E   O F   P O W E R :   S O L O M A N I   R I M
  Third Imperium vs Solomani Confederation
```

---

## OVERVIEW

You command the Third Imperium's political and military interests on a contested
border world near the Solomani Rim. Your adversary is the Solomani Confederation,
fighting to reclaim worlds they consider ancestrally Terran.

This game uses the **Mongoose Traveller v2 Universal World Profile (UWP)** as its
world-generation engine. Any valid UWP generates a unique political landscape:
different nations, leaders, ideologies, stability levels, and starting allegiances.

The world's government code, population, tech level, and atmosphere all influence
how many factions exist, how stable they are, and how susceptible they are to
Imperial or Solomani influence.

---

## SYSTEM REQUIREMENTS

**Version 1: Standalone (No dependencies)**
- Java 11+ Runtime Environment (JRE)
- A modern terminal supporting ANSI escape codes + Unicode box-drawing characters
  - Linux: Any terminal (xterm, GNOME Terminal, Konsole, Alacritty, etc.)
  - macOS: Terminal.app (macOS 10.14+) or iTerm2
  - Windows: Windows Terminal (recommended) or PowerShell 7+ with UTF-8 set
- Minimum terminal size: 120×40 characters

**Version 2: Full Lanterna Version (enhanced)**
- Java 11+ JDK (to build) or JRE (to run the pre-built JAR)
- Maven 3.6+ (to build)
- Works in a Swing window — no terminal size requirements

---

## HOW TO BUILD

### Option A: Standalone (no Maven, no Lanterna)
```bash
# Compile the single-file standalone game
javac TravellerBOP.java

# Or with explicit source/target for Java 11 compatibility:
javac --release 11 TravellerBOP.java
```

### Option B: Full Lanterna version (recommended)
```bash
cd traveller-balance
mvn package

# Creates: target/balance-of-power-1.0.jar
```

---

## HOW TO RUN

### Standalone version:
```bash
# Basic run (shows world selection screen)
java TravellerBOP

# Run with a specific UWP:
java TravellerBOP B867974-B

# Other example UWPs:
java TravellerBOP A785976-D    # High-tech populous world
java TravellerBOP C554732-A    # Agricultural colony
java TravellerBOP B544876-B    # Industrial world  
java TravellerBOP A998987-F    # Ultra-tech dense atmosphere world
java TravellerBOP E430100-3    # Desert backwater world
java TravellerBOP B000879-E    # Asteroid belt with billions!
```

### Full Lanterna version (opens a Swing window):
```bash
java -jar target/balance-of-power-1.0.jar
java -jar target/balance-of-power-1.0.jar B867974-B
```

### Windows Terminal setup (for proper Unicode):
```powershell
# Set UTF-8 code page
chcp 65001
# Then run as normal
java TravellerBOP
```

---

## THE UNIVERSAL WORLD PROFILE (UWP)

The UWP is the heart of Mongoose Traveller v2's world system. Format: `SAAHPGL-T`

```
Position  Name            Values
─────────────────────────────────────────────────────────
S         Starport        A=Excellent  B=Good  C=Routine  D=Poor  E=Frontier  X=None
A         Size            0=Asteroid   3=Small   6=Earth-like   A=Large
A         Atmosphere      0=None  3=Very Thin  6=Standard  8=Dense  C=Insidious
H         Hydrographics   0=Desert  3=30% water  7=70% water  A=Water World
P         Population      0=None  3=Thousands  6=Millions  9=Billions  A=Tens of Billions
G         Government      0=No Gov  4=Democracy  7=Balkanized  A=Charismatic Dictator
L         Law Level       0=No Law  3=Light  6=Moderate  9=High  B=Extreme
-         (separator)
T         Tech Level      0=Stone Age  5=Industrial  9=Early Space  C=Stellar  F=Ultra-Tech
```

### Example: B867974-B
```
B = Good starport (refined fuel, full repair)
8 = Large world (similar to Earth in gravity)
6 = Standard oxygen/nitrogen atmosphere  ← breathable!
7 = 70% water coverage  ← oceans
9 = Billions of inhabitants
7 = Balkanized government  ← MANY competing nations!
4 = Moderate law level
B = Tech Level 11 (Early Stellar — jump drives, energy weapons)
```
This generates a **Rich Garden World** with many competing political factions —
perfect for a Balance of Power scenario.

### Impact on Gameplay:
- **Government 7 (Balkanized)** → 5-9 competing nations, maximum political complexity
- **High Population (8-A)** → More factions, higher stakes
- **High Tech Level** → More stable nations, better economic output
- **High Law Level** → Militarized nations, troops have more impact
- **Trade codes (Ri, Ag, In)** → Better economic regeneration each turn

---

## GAMEPLAY

### Victory Conditions
- **Imperial Victory**: Achieve 80%+ population under Imperial control
- **Solomani Victory**: Reduce Imperial control to 20% or below
- **Time limit**: 20 turns — highest control % wins on points

### Each Turn:
1. **Allocate resources** — spend Imperial Credits (MCr) and Troop Battalions across nations
2. **End the turn** — the Solomani AI allocates its own resources
3. **Resolution** — each nation's loyalty shifts based on influence, random events fire
4. **Replenish** — new resources arrive based on current control levels

### Resource Strategy:
- **Credits** → Economic leverage: investment, bribery, infrastructure
- **Troops** → Military presence: direct coercion, but risks destabilization
- **More troops** than the enemy → Strong loyalty shift, but too many total troops = instability

### The Solomani AI:
- Prioritizes contested nations and counters your troop deployments
- Has comparable resources — the contest is real
- Will focus on flipping near-neutral nations rather than wasting on locked ones

### Random Events:
Each turn, nations may experience:
- Political scandals reducing stability
- Economic booms increasing popular support  
- Spontaneous popular alignment shifts
- Civil unrest in unstable regions
- Assassination attempts on leaders
- Imperial/Solomani courier contacts

---

## CONTROLS

```
Navigation:
  ↑ / ↓          Select nation (Nations view) / Scroll log (Log view)
  PgUp / PgDn     Scroll the message log

View Modes:
  [1]  Nations — Nation list + detailed view of selected nation
  [2]  Map — World data, subsector hex map, allegiance table
  [3]  Log — Full turn-by-turn event log
  [4]  Intel — Full intelligence briefing with statistics table

Resource Allocation:
  [C]  Add Credits to selected nation (prompts for amount)
  [R]  Remove Credits from selected nation (-20 at a time)
  [T]  Add Troops to selected nation (prompts for amount)
  [U]  Remove Troops from selected nation (-5 at a time)

Game:
  [E]  End Turn (commit all orders and resolve)
  [Q]  Quit
```

---

## THE POLITICAL LANDSCAPE

Nations are generated from the UWP with:
- **Solomani-leaning nations**: Led by leaders with Latin/Iberian names,
  ideologically aligned with the Solomani Cause
- **Imperial-leaning nations**: Led by leaders with traditional Vilani/Imperial
  names, loyal to the Third Imperium
- **Neutral/Pragmatic nations**: Swing votes — whoever spends more influence wins them

### Leader Titles (from Government Code):
```
0-1  Director (Corporate state)
2,4  President (Democratic)
3,9  Chancellor (Oligarchy/Bureaucracy)
5    Technocrat-General (Feudal Technocracy)
6    Governor (Captive state)
7    Comandante/Warlord (Balkanized)
8    Minister (Bureaucratic)
10   El Presidente / Archduke (Charismatic Dictator)
11   Marshal (Non-Charismatic)
12   Grand Oligarch (Charismatic Oligarchy)
13   High Priest (Theocracy)
```

---

## TRAVELLERMAP.COM INTEGRATION

The hex map screen (View 2) displays a stylized subsector hex grid inspired by
TravellerMap.com's classic hex layout, showing:
- Your contested world at hex 0302 (center of the display)
- Surrounding worlds with standard Traveller hex notation
- World type indicators (standard world ●, exotic world ◆)

For the real subsector map, visit: https://travellermap.com/
The default world (Hex 1809, Diaspora sector) is near the border between
the Third Imperium and the Solomani Confederation.

---

## PROJECT STRUCTURE

```
traveller-balance/
├── pom.xml                              # Maven build (Lanterna version)
├── README.md                            # This file
├── TravellerBOP.java                  # ← START HERE (no dependencies!)
└── src/main/java/com/traveller/balance/
    ├── Main.java                        # Lanterna entry point + setup screen
    ├── GameUI.java                      # Full Lanterna TUI renderer
    ├── GameState.java                   # Game state + turn resolution
    ├── Nation.java                      # Nation data + influence resolution
    ├── WorldGenerator.java              # UWP → nation generation
    └── WorldProfile.java                # Mongoose Traveller v2 UWP parser
```

**For most users: just compile and run `TravellerBOP.java`!**
The Lanterna version in `src/` offers a richer window-based experience but
requires Maven and Lanterna to build.

---

## EXAMPLE SESSIONS

### A Garden World (B867974-B) — Classic Balance of Power
7 competing nations, 60% of the planet is water, billions of inhabitants.
High tech means stable nations but also sophisticated Solomani agents.
The Balkanized government means shifting alliances — one nation's swing
can cascade into neighboring states.

### An Industrial World (B544876-B) — Corporate Intrigue
4-5 megacorporate enclaves competing for contracts. Credits matter more
than troops here. The tech level is high enough that economic pressure
is very effective. Watch for the Imperial megacorporate factor.

### A Backwater (E430100-3) — Simple but Decisive
Only 2-3 nations, minimal population, but each citizen's vote matters
more proportionally. The low tech means troops dominate over credits.
High risk of destabilization from military presence.

---

## LORE NOTES

The game is set on a world on the "best of the Solomani/Imperial border" —
the Solomani Rim sector, circa 1105 Imperial Standard (after the Solomani War,
1002-1020 IS). The Third Imperium holds the Solomani Rim sector but the
Confederation has never stopped agitating for those worlds it considers
"Solomani by right."

Key historical context:
- The **Solomani Hypothesis** (Terra = birthplace of all Humaniti) is the
  ideological foundation of the Confederation
- **Solomani Security (SolSec)** is the Confederation's intelligence arm —
  the AI represents their resources and covert operations
- The **Third Imperium** uses its megacorporations, nobility, and the
  **Imperial Interstellar Scout Service (IISS)** to maintain influence

---

## CREDITS & COMPATIBILITY

Game mechanics inspired by Chris Crawford's classic **Balance of Power** (1985).
World generation based on **Mongoose Traveller 2nd Edition** (2016) by Mongoose Publishing.
Universe details from the classic **Traveller** setting by Marc Miller (1977).
Hex map layout inspired by **TravellerMap.com** by Don Roberts.

This is an unofficial fan project. Traveller is a registered trademark of
Far Future Enterprises. Mongoose Traveller is published by Mongoose Publishing.

---

*"The Solomani believe Terra was the cradle of all Humaniti. The Imperium believes
Terra is just another world under its protection. Both are right. Both are wrong.
The border worlds decide which truth prevails."*
— Anonymous, Solomani Rim Affairs Quarterly, 1104 IS
