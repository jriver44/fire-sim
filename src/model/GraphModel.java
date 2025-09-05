package model;

import java.util.Collection;

/**
 * Minimal abstraction for any graph based world used by the simulator.
 */
public interface GraphModel {
    Collection<Node> getNodes();
    Collection<Edge> getEdge();
    Node getBaseStation();
}
