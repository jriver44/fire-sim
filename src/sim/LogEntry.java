package sim;

import javafx.geometry.Point2D;

/**
 * Record of log events for AGENT actions
 * @param agentId specific agent identifier
 * @param eventType agent action
 * @param location agent's current node location
 */
public record LogEntry(long agentId, SimulationEvent.EventType eventType, Point2D location) {
    // Human-readable form
    @Override
    public String toString() {
        switch (eventType) {
            case AGENT_CREATED -> {
                return "Agent " + agentId + " created at " + location;
            }
            case AGENT_MOVED -> {
                return "Agent " + agentId + " moved to " + location;
            }
            case AGENT_CONVERTED -> {
                return "Agent " + agentId + " converted to sentry at " + location;
            }

            case AGENT_DESTROYED -> {
                return "Agent " + agentId + " destroyed at " + location;
            }
            default -> {
                return "Agent " + agentId + " [" + eventType + "] at " + location;
            }
        }
    }
}
