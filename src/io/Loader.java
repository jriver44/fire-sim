package io;

import model.*;

import java.io.BufferedReader;
import java.io.IOException;

import java.nio.file.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Loads a plain-text description of a sensor network and turns it into immutable se instance.
 * Expected file syntax is:
 *  node x y
 *  edge x1 y1 x2 y2
 *  station x y
 *  fire x y
 * One station line and one fire line are mandatory everything else is optional and may appear in any order
 */
public final class Loader {

    /**
     * Parse the file path and return a fully wired network.
     * @param path String given file name
     * @return SensorNetwork from file
     * @throws IOException if the config omits the station or fire node
     */
    public static SensorNetwork load(Path path) throws IOException {
        List<Node> nodes = new ArrayList<>();
        List<Edge> edges = new ArrayList<>();
        Node base = null;
        Node fire = null;

        try (BufferedReader buffer = Files.newBufferedReader(path)) {
            for (String line; (line = buffer.readLine()) != null;) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] token = line.trim().split("\\s+");

                // Basic validation
                if (token.length < 3 || token.length > 5) {
                    throw new IllegalStateException("Invalid line in configuration: " + line);
                }
                switch(token[0].toLowerCase()) {
                    // Plain node
                    case "node" -> findOrCreate(nodes, token[1], token[2], Node.Type.NORMAL);
                    // Undirected edge
                    case "edge" -> {
                        if (token.length < 5) {
                            throw new IllegalStateException("Edge definition requires 5 tokens: " + line);
                        }
                        Node a = findOrCreate(nodes, token[1], token[2], Node.Type.NORMAL);
                        Node b = findOrCreate(nodes, token[3], token[4], Node.Type.NORMAL);
                        edges.add(new Edge(a, b));
                    }
                    // Other
                    case "station" -> base = findOrCreate(nodes, token[1], token[2], Node.Type.BASE_STATION);
                    case "fire" -> fire = findOrCreate(nodes, token[1], token[2], Node.Type.FIRE);
                }
            }
        }

        // Fail fast if the essential nodes are missing
        if (base == null || fire == null) {
            throw new IllegalStateException("Configuration must specify one station and one fire node each.");
        }
        return new SensorNetwork(nodes, edges, base, fire);
    }

    /**
     * Look up a node at (x, y) or create it if absent.
     * @param nodes list of nodes
     * @param xs list of x positions
     * @param ys list of y positions
     * @param requestedType type of node desired
     * @return found Node or new Node
     */
    private static Node findOrCreate(List<Node> nodes, String xs, String ys, Node.Type requestedType) {
        int x = Integer.parseInt(xs);
        int y = Integer.parseInt(ys);
        // Find node
        for (Node node : nodes) {
            if (node.getX() == x && node.getY() == y) {
                if (requestedType != Node.Type.NORMAL && node.getType() == Node.Type.NORMAL) {
                    node.setType(requestedType);
                }
                return node;
            }
        }
        // Create node
        Node node = new Node(x, y, requestedType);
        nodes.add(node);
        return node;
    }
}
