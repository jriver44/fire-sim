package sim;
import model.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;

import java.util.concurrent.atomic.AtomicLong;

/**
* Manages shared resources for the simulation run. This includes simulation bus, thread pool, and agent id registration.
 */
public final class SimulationContext {
    // Queue for publishing simulation events
    private final BlockingQueue<SimulationEvent> bus = new LinkedBlockingQueue<>();
    // Immutable sensor network model
    private final SensorNetwork network;
    // Executor for running agents in parallel
    private final ExecutorService executor = Executors.newCachedThreadPool();
    // Thread safe list of active agents id
    private final List<Agent> agents = Collections.synchronizedList(new ArrayList<>());
    // Unchanging id for agents
    private final AtomicLong idCounter = new AtomicLong(0);


    /**
     * Constructs context for a single simulation run
     * @param network immutable sensor network reference
     */
    public SimulationContext(SensorNetwork network) {
        this.network = network;
    }

    /**
     * Add an agent to the simulation and submit it for execution.
     * @param agent to add to run
     */
    public void addAgent(Agent agent) {
        agents.add(agent);
        executor.submit(agent);
    }

    /**
     * Remove an agent from the simulation
     * @param agent to remove from run
     */
    public void removeAgent(Agent agent) {
        agents.remove(agent);
    }


    // Getters and Setters
    public BlockingQueue<SimulationEvent> getBus() {return bus;}
    public ExecutorService getExecutor() {return executor;}
    // Default delay
    public long getStepDelayMs() {return 3000;}
    public Node getBaseStation() {return network.getBaseStation();}
    public long getNextAgentId() {return idCounter.incrementAndGet();}
}
