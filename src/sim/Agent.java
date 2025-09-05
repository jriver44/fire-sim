package sim;

import model.*;

import java.util.*;

/**
 * Represents an autonomous agent in the mobile fire simulator that can operate as a SCOUT or SENTRY.
 * Cloning behavior is supported and the class implements Runnable to allow concurrent execution within the SimulationContext
 */
public final class Agent implements Runnable {
    // Potential agent roles
    public enum Role { SCOUT, SENTRY }
    // Given role
    private Role role;
    // Current location
    private Node currentNode;
    // Shared context for accessing configuration
    private final SimulationContext context;
    // Unique Agent identifier
    private final long id;
    // Tracks the nodes visited by a SCOUT agent to avoid repeated exploration until all spots have been visited
    private final Set<Node> visitedNodes = new HashSet<>();
    // Stack representing the path to the next target
    private final Deque<Node> currentPath = new ArrayDeque<>();
    // The delay before the first move at initialization
    private final long startupDelayMS;
    // Indicates if the initial move delay for a clone has occurred
    private boolean firstMoveDone;
    // Ensures SENTRY clones only once per near fire node "exposure"
    private boolean clonesSpawned;
    // Random generator used to shuffle neighbor order in BFS
    private final Random random = new Random();

    /**
     * Creates a new agent
     * @param start location of initial node
     * @param role starting job, either SCOUT or SENTRY
     * @param context shared simulation context for event bus and configuration
     * @param isClone true if spawned
     */
    public Agent(Node start, Role role, SimulationContext context, boolean isClone) throws InterruptedException {
        this.id = context.getNextAgentId();
        this.currentNode = start;
        this.role = role;
        this.context = context;
        this.startupDelayMS = isClone ? context.getStepDelayMs() : 0;
        this.clonesSpawned = false;
        // Setup initial delay for SCOUT movement at base station
        this.firstMoveDone = role != Role.SCOUT;

        // occupy the start node
        currentNode.setAgent(this);
        visitedNodes.add(currentNode);

        // if we begin next to fire, immediately become sentry and clone once
        if (currentNode.isNearFire()) {
            this.role = Role.SENTRY;
            tryCloneFromYellow();
        }

        // Log creation
        this.context.getBus().put(
                new SimulationEvent(
                        SimulationEvent.EventType.AGENT_CREATED,
                        new LogEntry(id,
                                SimulationEvent.EventType.AGENT_CREATED,
                                currentNode.getPoint())
                )
        );
    }

    /**
     * Entry point for agent's thread execution and delegates for SCOUT/SENTRY logic.
     */
    @Override
    public void run() {
        try {
            if (role == Role.SCOUT) {
                runScout();
            } else if (role == Role.SENTRY) {
                runSentry();
            }
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        } finally {
            // Ensure removal from simulation on thread end
            context.removeAgent(this);
        }
    }

    /**
     * Main loop for SCOUT behavior:
     * - Converts to SENTRY upon encountering a near-fire node
     * - Uses BFS to find and move toward unvisited safe nodes
     */
    private void runScout() throws InterruptedException {
        // Apply startup delay for clones before first move
        if (!firstMoveDone && startupDelayMS > 0) {
            Thread.sleep(startupDelayMS);
            firstMoveDone = true;
        }

        while (!Thread.currentThread().isInterrupted()) {
            // upon reaching a “yellow” node, convert & clone once
            if (currentNode.isNearFire()) {
                if (role == Role.SCOUT) {
                    role = Role.SENTRY;
                    // Log entry creation
                    context.getBus().put(
                            new SimulationEvent(
                                    SimulationEvent.EventType.AGENT_CONVERTED,
                                    new LogEntry(id,
                                            SimulationEvent.EventType.AGENT_CONVERTED,
                                            currentNode.getPoint())
                            )
                    );
                    tryCloneFromYellow();
                }
                Thread.sleep(context.getStepDelayMs());
                continue;
            }
            // Determines next potential node to move to
            Node next = chooseNextMove();
            if (next == null) {
                // Reset visited history when all nodes discovered in case fire isn't found.
                visitedNodes.clear();
                currentPath.clear();
                continue;
            }
            moveTo(next);
            Thread.sleep(context.getStepDelayMs());
        }
    }

    /**
     * Main loop for SENTRY behavior that will attempt to clone near-fire nodes
     */
    private void runSentry() throws InterruptedException {
        while (!Thread.currentThread().isInterrupted()) {
            if (currentNode.isNearFire() && !clonesSpawned) {
                tryCloneFromYellow();
                clonesSpawned = true;
            }
            Thread.sleep(context.getStepDelayMs());
        }
    }

    /**
     * Uses breadth-first search to locate the nearest unvisited and safe node. It builds the path to that
     * node and returns the first step
     *
     * @return next move for the node to move to, or null if noe found
     */
    private Node chooseNextMove() {
        // Reuse any already noticed path hops
        while (!currentPath.isEmpty()) {
            Node hop = currentPath.pop();
            if (currentNode.getNeighbors().contains(hop)
                    && !hop.isOnFire()
                    && !hop.isOccupied()) {
                return hop;
            }
        }
        // BFS setup
        Queue<Node> queue = new LinkedList<>();
        Map<Node,Node> parent = new HashMap<>();
        Set<Node> seen = new HashSet<>();

        queue.add(currentNode);
        seen.add(currentNode);
        Node goal = null;

        // Search loop
        while (!queue.isEmpty() && goal == null) {
            Node node = queue.poll();
            List<Node> neighs = new ArrayList<>(node.getNeighbors());
            Collections.shuffle(neighs, random);

            for (Node n : neighs) {
                if (n.isOnFire() || n.isOccupied() || seen.contains(n)) continue;
                parent.put(n, node);
                seen.add(n);
                if (!visitedNodes.contains(n)) {
                    goal = n;
                    break;
                }
                queue.add(n);
            }
        }

        if (goal == null) return null;

        // Backtrack to build path
        for (Node n = goal; n != currentNode; n = parent.get(n)) {
            currentPath.push(n);
        }
        return currentPath.isEmpty() ? null : currentPath.pop();
    }

    /**
     * Moves agent to specified node, updating occupancy, and it reuses locking on node objects to
     * prevent deadlocks
     *
     * @param nextNode the destination for the agent
     */
    private void moveTo(Node nextNode) throws InterruptedException {
        if (nextNode.isOccupied()) return;

        if (compareNodes(currentNode, nextNode) < 0) {
            synchronized (currentNode) {
                synchronized (nextNode) {
                    performMove(nextNode);
                }
            }
        } else {
            synchronized (nextNode) {
                synchronized (currentNode) {
                    performMove(nextNode);
                }
            }
        }
    }

    /**
     * Helper method for moveTo
     * @param nextNode to move to
     */
    private void performMove(Node nextNode) throws InterruptedException {
        if (nextNode.isOccupied() || nextNode.isOnFire()) return;
        currentNode.setAgent(null);

        currentNode = nextNode;
        currentNode.setAgent(this);
        visitedNodes.add(currentNode);

        context.getBus().put(
                new SimulationEvent(
                                SimulationEvent.EventType.AGENT_MOVED,
                                new LogEntry(id,
                                        SimulationEvent.EventType.AGENT_MOVED,
                                        currentNode.getPoint())));
    }

    /**
     * Compares two nodes by their coordinates for consistent locking order
     * @param a first node
     * @param b second node
     * @return negative if a < b or positive if a > b
     */
    private int compareNodes(Node a, Node b) {
        if (a.getX() != b.getX()) {
            return a.getX() - b.getX();
        }
        return a.getY() - b.getY();
    }

    /**
     * Attempts to spawn a sentry clone on all adjacent safe and unoccupied nodes
     */
    private void tryCloneFromYellow() throws InterruptedException {
        for (Node n : currentNode.getNeighbors()) {
            if (!n.isOccupied() && !n.isOnFire()) {
                Agent clone =
                        new Agent(n, Role.SENTRY, context, true);
                context.addAgent(clone);
            }
        }
    }
    // Getters and setters
    public long getId() { return id; }

}



