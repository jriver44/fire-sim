package model;

/**
 * Undirected link between two nodes. The record is intentionally simple and just an immutable pair plus a
 * helpful for debugging output
 *
 * @param a coordinates of first edge vertex
 * @param b coordinates of second edge vertext
 */
public record Edge(Node a, Node b) {
    /**
     * Creates an edge connecting a and b
     */
    public Edge {
    }

    @Override
    public String toString() {
        return a + " <---> " + b;
    }
}
