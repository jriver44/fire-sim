package sim;

import model.*;

import java.util.Random;

import javafx.scene.paint.Color;

/**
 * Represents a sensor node task that handles fire spreading logic and event publishing
 */

public final class SensorNode implements Runnable {
    // Domain model for this node (immutable reference)
    private final Node self;
    // Shared simulation context for event bus and agent management
    private final SimulationContext context;
    // Indicates if the node has already broadcast
    private boolean broadcastDone = false;
    // Static lock for serializing fire spread
    private static final Object FIRE_SPREAD_LOCK = new Object();
    // Random number generator
    private final Random random = new Random();

    /**
     * Creates a runnable sensor node
     * @param node underlying data/model object
     * @param context simulation context
     */
    public SensorNode(Node node, SimulationContext context) {
        this.self = node;
        this.context = context;
    }

    /**
     * Main execution for the node.
     */
    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {

                // Continue if node set on fire recently and do one last broadCast
                if (!self.isOnFire() && self.isNearFire() && !broadcastDone) {
                    Thread.sleep(getRandomizedDelay(context.getStepDelayMs() * 10));
                    // Destroy agent if lit on fire
                    Agent occupant = self.getAgent();
                    if (occupant != null) {
                        context.getBus().put(
                                new SimulationEvent(SimulationEvent.EventType.AGENT_DESTROYED, new LogEntry(occupant.getId(),
                                        SimulationEvent.EventType.AGENT_DESTROYED, self.getPoint())));
                        context.removeAgent(occupant);
                    }
                        // Spread fire and add it to the event bus
                    self.setType(Node.Type.FIRE);
                    self.setNearFire(false);
                    context.getBus().put(new SimulationEvent(SimulationEvent.EventType.NODE_STATE_CHANGE,
                            new Object[] {
                                    self.getPoint(),
                                    Color.RED
                            }));

                    // Send one last message to neighbors
                    broadcastToNeighbors();
                    broadcastDone = true;
                    return;
                }

                // If on fire and dead, skip
                if (self.isOnFire() && broadcastDone) {
                    return;
                }

                Thread.sleep(100);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Method to get randomized delay for fire spread.
     * @param baseDelay that the fire should use
     * @return base delay times the factor of a random double
     */
    private long getRandomizedDelay(long baseDelay) {
        double factor = 0.5 + random.nextDouble();
        return (long) (baseDelay * factor);
    }

    /**
     * Method that broadcasts to neighbors that it is on fire and forces node state change for neighbors,
     * setting them to near fire.
     */
    private void broadcastToNeighbors() {
        synchronized (FIRE_SPREAD_LOCK) {
            for (Node neighbor : self.getNeighbors()) {
                if (!neighbor.isOnFire() && !neighbor.isNearFire() && !neighbor.isBaseStation()) {
                    neighbor.setNearFire(true);
                    // If near fire then initiate node state change
                    try {
                        context.getBus().put(new SimulationEvent(
                                SimulationEvent.EventType.NODE_STATE_CHANGE,
                                new Object[]{
                                        neighbor.getPoint(),
                                        Color.YELLOW}));
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        }
    }
}
