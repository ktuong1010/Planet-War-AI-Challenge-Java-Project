# Planet Wars AI Agent

Maven-based Planet Wars RTS game with MCTS AI and JavaFX UI.

## Core Concept (2-Player RTS)

This project is a simplified real-time strategy game for two players:

- Each side controls one or more planets.
- Players send ships from owned planets to capture neutral/enemy planets.
- Win condition: eliminate the opponent (no planets and no fleets).

## Gameplay Mechanics

### 1) Planets

Each planet has:

- `ships`: current garrison
- `growth`: growth attribute from map data

In the current rules, every owned planet gains ships over time (per tick).

### 2) Actions

The player chooses a source planet `A`, a destination planet `B`, and a ship amount:

- Ships are removed from `A` when the order is applied.
- Fleets travel with delay based on distance (not instant teleport).

### 3) Fleet Movement

Fleets move from source to destination over multiple ticks.
Each tick reduces `turnsRemaining` until arrival.

### 4) Combat / Capture Resolution

When fleets arrive at a planet, forces are resolved in one step:

- Same-side arrivals reinforce that side.
- Opposing forces fight.
- If one side is strictly strongest, it owns the planet with remaining ships.
- If top forces tie, the planet becomes neutral.

## Real-Time Tick Loop

The game runs on a real-time tick schedule:

1. Collect queued player orders for this tick.
2. Get AI orders.
3. Advance the forward model:
   - planet growth
   - fleet movement
   - arrival/combat resolution
4. Render updated state and continue next tick.

## Why It Fits AI Research

This platform is suitable for AI experimentation because:

- The forward model is explicit and fast.
- State copying is cheap for simulation.
- The action space supports planning/search methods.

Good use cases:

- MCTS (Monte Carlo Tree Search)
- Planning-based agents

## UI (portrait / phone-style)

The main window uses a **9:16** aspect (`540×960` in `Main.java`) and is fixed-size. The map shows many planets (`src/main/resources/maps/default.txt`), a flow-field background, star dots, **cyan (P1) / yellow (P2) / grey (neutral)** planets, and a top HUD (`P1` / `P2` ship totals + center status).

## System Requirements

### Hardware

- **CPU**: Any modern desktop/laptop CPU (the game logic is lightweight).
- **RAM**: 4GB+ recommended (Java + IDE + OS background processes).
- **GPU**: Optional; JavaFX can use GPU acceleration, but this project is primarily CPU-bound.

### Software

- **Windows 10/11**
- **JDK 17+**
- **Maven** (optional) — the project includes Maven Wrapper (`mvnw.cmd`).
- **Python 3.x** (optional, only for plotting performance charts).

## Build & Run

No need to install Maven: use the wrapper (Windows):

```cmd
.\mvnw.cmd compile javafx:run
```

On Linux/Mac (if you add `mvnw`): `./mvnw compile javafx:run`.

### Run from JAR (no Maven after build)

JavaFX cannot be reliably started with a single “uber” `java -jar` on all JDKs. This project builds a **distribution ZIP** that contains the app JAR, all dependencies under `lib/`, and `run.bat`.

1. Build:

```cmd
.\mvnw.cmd clean package -DskipTests
```

2. Unzip:

`target/planet-wars-ai-1.0.0-SNAPSHOT-dist.zip`

3. Open the folder `planet-wars-ai/` inside the zip and double‑click **`run.bat`**, or run:

```cmd
cd planet-wars-ai
java --module-path lib --add-modules javafx.controls,javafx.fxml -cp planet-wars-ai-1.0.0-SNAPSHOT.jar com.planetwars.Main
```

Requires **JDK 17+** on the machine where you run the game. Set `javafx.platform` in `pom.xml` (`win` / `linux` / `mac`) to match the OS **when you build** the ZIP.

If Maven is installed and on `PATH`: `mvn compile javafx:run`.

Or run main class `com.planetwars.Main` from your IDE (with JavaFX on module path). JDK 17+:

```
--module-path <path-to-javafx-sdk>/lib --add-modules javafx.controls,javafx.fxml
```

## Structure

- `model` – Planet, Fleet, GameState, Order
- `engine` – GameEngine (forward model: growth, move, combat)
- `parser` – MapParser (load map from resource/file)
- `ai` – Agent, MCTSAgent, FixedOrderAgent, HeuristicEvaluator
- `game` – GameLoop (two-agent battle + listener)
- `ui` – GameView, GameCanvas (JavaFX)

## Project Structure (detailed)

```text
.
├─ .mvn/                          # Maven Wrapper files
├─ scripts/                       # Performance scripts (Windows)
│  ├─ monitor.ps1                 # Records CPU/RAM/GPU(process)/tick-latency to CSV
│  ├─ plot_metrics.py             # Plots CSV → PNG
│  └─ README.md                   # Beginner-friendly instructions
├─ src/
│  ├─ main/
│  │  ├─ java/com/planetwars/
│  │  │  ├─ Main.java             # JavaFX entry point (fixed-size portrait window)
│  │  │  ├─ ai/                   # AI agents (NPC + helpers)
│  │  │  │  ├─ Agent.java
│  │  │  │  ├─ FixedOrderAgent.java
│  │  │  │  ├─ HeuristicEvaluator.java
│  │  │  │  └─ MCTSAgent.java
│  │  │  ├─ engine/
│  │  │  │  └─ GameEngine.java    # Forward model (apply orders, growth, move, combat)
│  │  │  ├─ game/
│  │  │  │  └─ GameLoop.java      # Turn-based runner (used for simulation utilities)
│  │  │  ├─ model/                # Core game state objects
│  │  │  │  ├─ Fleet.java
│  │  │  │  ├─ GameState.java
│  │  │  │  ├─ Order.java
│  │  │  │  └─ Planet.java
│  │  │  ├─ parser/
│  │  │  │  └─ MapParser.java     # Map loader
│  │  │  └─ ui/
│  │  │     ├─ GameCanvas.java    # Rendering + hit-testing
│  │  │     └─ GameView.java      # UI + real-time tick loop + HUD + input
│  │  └─ resources/maps/
│  │     └─ default.txt           # Default map
├─ README.md                       # This file
├─ mvnw.cmd                        # Maven Wrapper (Windows)
└─ pom.xml                         # Build config
```

## Default map

`src/main/resources/maps/default.txt`: many planets; format per line: `x y owner ships growth`. P1 and P2 home planets start with **20 ships** each (see first two lines).

## Controls

- **Tap** your planet (cyan) → **tap** target (grey/yellow) → enter **Ships** → **Add**. Repeat to queue several attacks in one turn (e.g. 20 + 10 from two planets to one target). **Clear queue** resets the list.
- **Pause / Resume** – Pause or continue the real-time tick loop.
- **Reset** – Reload map.

## Performance Evaluation (CPU/RAM/GPU + Tick Latency)

### What we measure

- **CPU (java process)**: how much CPU the game consumes.
- **RAM (working set / private bytes)**: memory footprint.
- **GPU 3D (process-only, best-effort)**: GPU utilization for the game process (may be blank depending on drivers/counters).
- **Tick latency (ms)**: how long one tick takes to process (AI + game update).

### How we measure (Windows)

1) Start the game:

```powershell
.\mvnw.cmd javafx:run
```

2) Record metrics (example: 2 minutes):

```powershell
powershell -ExecutionPolicy Bypass -File scripts/monitor.ps1 -DurationSeconds 120
```

This writes a CSV under `metrics/planetwars_metrics_*.csv`.

3) Plot metrics to a PNG:

```powershell
python -m pip install matplotlib
python scripts\plot_metrics.py metrics\planetwars_metrics_YYYYMMDD_HHMMSS.csv
```

### How to interpret results

- **CPU spikes** are normal in a tick-based game (AI/engine work happens in bursts).
- **Stable RAM** over time suggests no immediate memory leak in the measured window.
- **Tick latency** should remain low relative to the tick interval (2 seconds). Spikes may occur due to OS scheduling, GC, or heavier AI computation.

## Author

- Khanh Tuong Nguyen

## Acknowledgements

- Doina Logofatu, Professor at Frankfurt University of Applied Sciences


