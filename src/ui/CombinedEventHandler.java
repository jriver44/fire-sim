package ui;

import sim.*;

import java.util.concurrent.BlockingQueue;

import javafx.geometry.Point2D;

import javafx.scene.paint.Color;

/**
 * Consumes simulation event from a BlockingQueue and dispatches updates to the GraphPane (node colors, agent positions)
 * and LogPanel. Supports pause/play.
 */

public class CombinedEventHandler implements Runnable {
    // Pane for showing nodes and agent location
    private final GraphPane graphPane;
    // Pane for displaying log messages
    private final LogPanel logPanel;
    // Queue of simulation events to process
    private final BlockingQueue<SimulationEvent> bus;
    // Base station coordinates
    private final Point2D basePoint;

    /* True if processing is paused
    private volatile boolean paused = false
    // Lock object for pause/play synchronization
    private final Object pauseLock = new Object(); */

    // True if processing is running
    private volatile boolean running = true;
    /**
     * Construct the combined event handler that consolidates all the simulation points in the GUI and back end
     * @param graphPane updates for visual changes
     * @param logPanel panel to append log messages
     * @param bus blocking queue providing simulation events
     * @param basePoint coordinates of the base station nodes.
     */
    public CombinedEventHandler(GraphPane graphPane, LogPanel logPanel, BlockingQueue<SimulationEvent> bus,
                                Point2D basePoint) {
        this.graphPane = graphPane;
        this.logPanel = logPanel;
        this.bus = bus;
        this.basePoint = basePoint;
    }

    /**
     * Continuously takes events from the queue and handles them according to type. Stops when interrupted
     */
    @Override
    public void run() {
        try {
            while (running) {
                /* Wait if paused TODO: Set up pause and play. Should be close
                synchronized (pauseLock) {
                    while (paused) {
                        pauseLock.wait();
                    }
                } */
                // Take current event from bus
                SimulationEvent event = bus.take();

                switch (event.type()) {
                    case NODE_STATE_CHANGE -> {
                        // Update new state change for node
                        Object[] data = (Object[]) event.payload();
                        Point2D location = (Point2D) data[0];
                        Color newColor = (Color) data[1];

                        // Check to make sure we aren't updating base point
                        if (!location.equals(basePoint)) {
                            graphPane.updateNodeState(location, newColor);
                        }
                    }

                    case AGENT_MOVED -> {
                        // Update location for move agent
                        LogEntry entry = (LogEntry) event.payload();
                        graphPane.updateAgentPosition(entry.agentId(), entry.location());
                    }

                    case AGENT_CREATED -> {
                        // Update log when agent created
                        LogEntry entry = (LogEntry) event.payload();
                        graphPane.updateAgentPosition(entry.agentId(), entry.location());
                        logPanel.appendLog(entry);
                    }
                    /*
                    Old code for displaying agent conversion for debugging
                    case AGENT_CONVERTED -> {
                        LogEntry entry = (LogEntry) event.payload();
                        graphPane.updateAgentPosition(entry.agentId(), entry.location());
                    }

                     */

                    // Update graph pane when agent is destroyed
                    case AGENT_DESTROYED -> {
                        LogEntry entry = (LogEntry) event.payload();
                        graphPane.removeAgentCircle(entry.agentId());
                    }

                    default -> {}
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /*
    public void pause() {
        paused = true;
    }

    public void play() {
        synchronized (pauseLock) {
            bus.clear();
            paused = false;
            pauseLock.notifyAll();
        }
    }
    */

    public void setRunning(Boolean isRunning) {
        running = isRunning;
    }
}
