package sim;

/**
 * Immutable event message containing a type and its associated payload. Safe for cross-thread publishing
 * of the shared event bus.
 * @param type
 * @param payload
 */
public record SimulationEvent(EventType type, Object payload) {

    /**
     * Enumerates all event categories that can be published onto the bus. Types should be self-explanatory
     */
    public enum EventType {
        NODE_STATE_CHANGE,
        AGENT_MOVED,
        AGENT_CREATED,
        AGENT_CONVERTED,
        AGENT_DESTROYED
    }
}
