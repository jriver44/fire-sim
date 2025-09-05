package model;

import javafx.geometry.Point2D;
import javafx.scene.paint.Color;
import sim.Agent;

import java.util.*;

/**
 * A single vertex in the sensor network. The class is mostly a data holder, but it also tracks transient state such
 * as which {@link Agent} (if any) is standing on it and whether the node next to it is on fire
 */

public class Node {
    // ENUM type
    public enum Type {NORMAL, BASE_STATION, FIRE}

    // Instance variable
    private final int x;
    private final int y;
    private Type type;
    private final List<Node> neighbors;
    private Agent agent = null;
    private volatile boolean nearFire;

    /**
     * Node constructor
     * @param x point
     * @param y point
     * @param type of node
     */
    public Node(int x, int y, Type type) {
        this.x = x;
        this.y = y;
        this.type = type;
        this.nearFire = false;

        this.neighbors = new ArrayList<>();
    }


    // Identity helpers
    @Override
    public int hashCode() {
        return Objects.hash(x, y);
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) return true;
        if (!(object instanceof Node node)) return false;
        return x == node.x && y == node.y;
    }

    @Override
    public String toString() {
        return "(" + x + ", " + y + ")";
    }

    // Getters and setters
    public int getX() {return x;}

    public int getY() {return y;}

    public Point2D getPoint() {return new Point2D(x, y);}

    public Type getType() {return type;}

    public void setType(Type type) {this.type = type;}

    public List<Node> getNeighbors() {return neighbors;}

    public String getLabel() {
        return toString();
    }

    public Color getColor() {
        if (isBaseStation()) {
            return Color.GREEN;
        } else if (isOnFire()) {
            return Color.RED;
        } else if (isNearFire()) {
            return Color.YELLOW;
        } else {
            return Color.BLUE;
        }
    }

    // Thread safe agent occupation
    public synchronized Agent getAgent() {return agent;}

    public synchronized void setAgent(Agent a) {agent = a;}

    public synchronized boolean isOccupied() {return agent != null;}

    // Other
    public boolean isBaseStation() {return type == Type.BASE_STATION;}

    public boolean isOnFire() {return type == Type.FIRE;}

    public boolean isNearFire() {return nearFire;}

    public void setNearFire(boolean bool) {nearFire = bool;}

}