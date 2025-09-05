# Wireless Sensor Network Fire Monitoring Simulation

A multithreaded Java & JavaFX application that models a wireless sensor network tasked with detecting and containing a spreading fire.  
Sensor nodes broadcast fire warnings, while mobile **scout** traverse the graph and stationary **sentry** agents watch fires, and clone themselves
int an attempt to surround the blaze.
The entire simulation is rendered in real-time with a basic interactive UI.

---

## Features

* Load any graph topology from a plain-text configuration file at startup
* Real-time JavaFX visualisation of nodes, agents, and fire state
* Event-driven architecture built on a single **BlockingQueue** (see `SimulationEvent`)
* Fully concurrent execution. Each sensor node and agent runs in its own thread
* Base-station log that records agent creation events, displayed in a resizable table
* One-click **Reset** to reload the configuration and restart every thread on the fly

---

## Directory Layout

```
project-root/
│
├─ ui/
│   ├─ MainApp.java          # JavaFX entry point & top-level controller
│   ├─ CombinedEventHandler.java  # Routes events from the bus to UI widgets
│   ├─ GraphPane.java        # Draws nodes, edges, and agent icons
│   └─ LogPanel.java         # TableView that shows the “Base Station Log”
│
├─ sim/
│   ├─ Agent.java            # Mobile agents (scout/sentry) & cloning logic
│   ├─ SensorNode.java       # Fire-spreading behaviour for each sensor
│   ├─ SimulationContext.java# Shared executor, id counter, and event bus
│   ├─ SimulationEvent.java  # Immutable cross-thread message record
│   └─ LogEntry.java         # Payload used for AGENT_* event types
│
├─ io/
│   └─ Loader.java           # Parses configuration files into a SensorNetwork
│
├─ model/                    # Domain classes (Node, Edge, SensorNetwork)
│   ├─ Node.java             # Vertex with fire/base metadata & thread‑safe agent slot
│   ├─ Edge.java             # Immutable undirected link between two nodes
│   ├─ SensorNetwork.java    # Immutable snapshot; wires neighbors & flags near‑fire nodes
│   └─ GraphModel.java       # Minimal interface consumed by UI layer
│
└─ example_config/           # Other files available for test but these three show behavior well.
    ├─ sample2.txt
    ├─ 5_5sample.txt
    ├─ cycleGraph.txt
   
```

---

## Configuration File Format

```
node     x  y               # Regular sensor node
edge     x1 y1  x2 y2       # Undirected edge between two nodes
station  x  y               # **Exactly one** base-station node is required
fire     x  y               # **Exactly one** initial fire node is required
```
All coordinates are integers.  Lines may appear in any order and may be commented out with `#`.

---

## Building & Running

### Prerequisites

* **JDK 21** or newer
* **JavaFX 21** SDK (if not bundled with the JDK)

Double click jar file in project-4-fire-simulation-project-4-group-27, and it will open if you have correct
JavaFX version installed. You can also run: java -jar out/artifacts/fire_sim_jar/fire-sim.jar example_config/**insert desired file name here**.txt

```

---

## Using the Simulator

* **White nodes** – safe   |   **Yellow nodes** – near fire   |   **Red nodes** – on fire
* Brown-outlined circles represent mobile agents.  Their IDs appear in the Base-Station Log.
* Click **⟲ Reset** at any time to reload the same configuration and restart every thread.
* Pause / Play controls are stubbed out in `CombinedEventHandler`.
* Fire spreads randomly and can be adjusted with the final delay variable in simulation context. 

---
\
## Known Bugs
 
* Agent cloning occasionaly logs out of order
* Agent creation logs incorrectly when fire spreads to node before cloning. Program still works but it is noticeable.

## Extending & Customising

| Task                               | Where to start |
|------------------------------------|----------------|
| Implement Pause / Play             | `CombinedEventHandler#paused`  |
| Add more detailed logging (moves, destruction) | `LogPanel`, `SimulationEvent` |
| Tune simulation speed              | `SimulationContext#getStepDelayMs()`|
| Support multiple simultaneous fires| `SensorNode` & `Loader` |

---

## Authors

*Joshua Rivera*  — Co-developer  
*Justin Batchelar - Co-developer
