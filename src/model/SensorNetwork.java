package model;

import java.util.Collection;
import java.util.List;

/**
 * Immutable snapshot of the entire sensor network's topology. It stores all nodes and edges, wires
 * neighbouring nodes for fast look-ups, and marks the nodes that border the fire so agents can rect quickly.
 */

public class SensorNetwork implements GraphModel {
    // Instance variable
    private final List<Node> nodes;
    private final List<Edge> edges;
    private final Node baseStation;

    /**
     * Builds a fully initialised readable network
     * @param nodes all vertices
     * @param edges all edges
     * @param baseStation node
     * @param fireNode node
     */
    public SensorNetwork(List<Node> nodes, List<Edge> edges, Node baseStation, Node fireNode) {
        this.nodes = List.copyOf(nodes);
        this.edges = List.copyOf(edges);
        this.baseStation = baseStation;

        // Populate neighbour lists for O(1) traversal
        for (Edge edge : edges) {
            edge.a().getNeighbors().add(edge.b());
            edge.b().getNeighbors().add(edge.a());
        }

        // Flag nodes adjacent to the fire
        for (Node node : fireNode.getNeighbors()) {
            node.setNearFire(true);
        }
    }

    // Getters and Setters
    @Override
    public Collection<Node> getNodes() {return nodes;}

    @Override
    public Collection<Edge> getEdge() {return edges;}

    @Override
    public Node getBaseStation() {return baseStation;}
}
