package ui;
import model.*;

import java.util.*;

import javafx.application.Platform;

import javafx.beans.value.ObservableValue;
import javafx.beans.value.ChangeListener;

import javafx.geometry.Bounds;
import javafx.geometry.Point2D;

import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.Group;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.text.Text;

/**
 * Displays a wireless sensor network graph and supports live, thread-safe updates of node colors and agent positions
 */

public class GraphPane extends Pane {
    // Scale factor for converting model units to screen pixels
    private static final double SCALE = 50.0;
    // Radius (pixels) of circle used for an ordinary sensor node.
    private static final double NODE_RADIUS = 5.0;
    // Radius (pixels) of circle used to depict mobile agent
    private static final double AGENT_RADIUS = 5.0; // Radius for the agent circle

    // Group holding all graph elements (edges and nodes etc.).
    private final Group graphGroup = new Group();

    // Mapping for node coordinates (in Point2D) to the corresponding Circle shape
    private final Map<Point2D, Circle> nodeMap = new HashMap<>();
    // Cached original untransformed bounds of the graph.
    private Bounds originalBounds;
    // Map agent ids to their circles for position updates and removals
    private final Map<Long, Circle> agentCircles = new HashMap<>();

    /**
     * Constructs GraphPane and builds the static graph scene. Sets up the resizing behavior as well.
     * @param model immutable snapshot of the wireless-sensor-network topology
     */
    public GraphPane(GraphModel model) {
        // Light grey background so white sensor nodes will be visible
        setStyle("-fx-background-color:#eeeeee");
        // Immutable snapshot of the graph's topography
        buildGraph(model);

        // Order matters for the group and must be added before we apply any transformations
        getChildren().add(graphGroup);

        // Cached bounds for initial layout
        Platform.runLater(this::cacheBounds);

        // Listen for when pane is resized, then we will recompute the transformation
        ChangeListener<Number> sizeListener = (ObservableValue<? extends Number> observer, Number a, Number b) -> updateTransform();
        widthProperty().addListener(sizeListener);
        heightProperty().addListener(sizeListener);
    }

    /**
     * Builds the static scene graph of edges, nodes, and labels
     * @param graph immutable model to render
     */
    private void buildGraph(GraphModel graph) {
        // Draw edges first so they will be underneath the node
        for (Edge edge : graph.getEdge()) {
            Line line = new Line (
                    edge.a().getX() * SCALE,
                    edge.a().getY() * SCALE,
                    edge.b().getX() * SCALE,
                    edge.b().getY() * SCALE);
            graphGroup.getChildren().add(line);
        }

        // Draw nodes and labels
        for (Node node : graph.getNodes()) {
            Color fill = node.getColor();

            // Create circle
            Circle circle = new Circle(
                    node.getX() * SCALE,
                    node.getY() * SCALE,
                    NODE_RADIUS, fill);

            circle.setStroke(Color.BLACK);
            nodeMap.put(node.getPoint(), circle);
            graphGroup.getChildren().add(circle);

            // Create text label
            String labelText = node.getLabel();

            if (labelText == null || labelText.isEmpty()) {
                labelText = "(" + node.getX() + ", " + node.getY() + ")";
            }

            Text label = new Text(labelText);
            label.setFill(Color.BLACK);

            // Start at default offset of right above node
            double defaultOffsetX = NODE_RADIUS + 5;
            double defaultOffsetY = -NODE_RADIUS - 5;

            label.layoutXProperty().bind(circle.centerXProperty().add(defaultOffsetX));
            label.layoutYProperty().bind(circle.centerYProperty().subtract(defaultOffsetY));

            // Add a listener to try several candidates at once if a collision is found
            label.boundsInParentProperty().addListener((obs, oldBounds, newBounds) -> {
                // Allows us to update layout manually
                label.layoutXProperty().unbind();
                label.layoutYProperty().unbind();

                // Computes the current circle's position
                double baseX = circle.getCenterX();
                double baseY = circle.getCenterY();

                // Defines a list of candidate offsets to the circle's center
                double[][] candidateOffsets = {
                        {baseX + defaultOffsetX, baseY - defaultOffsetY},
                        {baseX + defaultOffsetX, baseY + defaultOffsetX},
                        {baseX - NODE_RADIUS - label.getBoundsInLocal().getWidth() - 5, baseY - defaultOffsetY},
                        {baseX - NODE_RADIUS - label.getBoundsInLocal().getWidth() - 5, baseY + defaultOffsetX},
                        {baseX + defaultOffsetX, baseY},
                        {baseX, baseY - defaultOffsetY},
                        {baseX, baseY + defaultOffsetX},
                        {baseX - NODE_RADIUS - label.getBoundsInLocal().getWidth() - 5, baseY}
                };

                // Iterates over a candidate offset
                for (double[] offset : candidateOffsets) {
                    label.setLayoutX(offset[0]);
                    label.setLayoutY(offset[1]);

                    Bounds candidateBounds = label.getBoundsInParent();

                    // Checks for intersection with other scene element with able filtered out
                    boolean collision = graphGroup.getChildren().stream().filter(n -> n != label && (n instanceof Circle || n instanceof Line || n instanceof Text)).anyMatch(
                            n -> candidateBounds.intersects(n.getBoundsInParent()));

                    // Candidate position is clear, exit the loop
                    if (!collision) {
                        return;
                    }
                }
            });
            graphGroup.getChildren().add(label);
        }
    }


     /**
      * Cache the graph's original bounds and starts the first transformation to center graph
     **/
    private void cacheBounds() {
        originalBounds = graphGroup.getLayoutBounds();
        updateTransform();
    }

    /**
     * Computes the scale and translation of the graph so it is centered in the pane area. The algorithm never up-scales
     * it only shrinks when needed.
     */
    private void updateTransform() {
        // Nothing to do
        if (getWidth() <= 0 || getHeight() <= 0 || originalBounds == null) return;

        // Keeps a small margin so nodes never touch the edge
        double pad = 20;

        double adjustWidth = getWidth() - 2 * pad;
        double adjustHeight = getHeight() - 2 * pad;

        // Scales down but never enlarges beyond 1 : 1
        double x1 = Math.min(1, adjustWidth/originalBounds.getWidth());
        double y1 = Math.min(1, adjustHeight/originalBounds.getHeight());

        double scale = Math.min(x1, y1);

        // Translate so the (scaled) graph is centered
        double x2 = (getWidth() - originalBounds.getWidth() * scale) / 2 - originalBounds.getMinX() * scale;
        double y2 = (getHeight() - originalBounds.getHeight() * scale) / 2 - originalBounds.getMinY() * scale;

        graphGroup.setScaleX(scale);
        graphGroup.setScaleY(scale);
        graphGroup.setTranslateX(x2);
        graphGroup.setTranslateY(y2);
    }

    /**
     * Changes fill colour of the node located at a certain point. Safe from threads
     * @param point coordinates of the node to update
     * @param color new fill colour
     */
    public void updateNodeState(Point2D point, Color color) {
        Platform.runLater(() -> {
            Circle circle = nodeMap.get(point);
            if (circle != null) {
                circle.setFill(color);
            }
        });
    }

    /**
     * Updates or creates the circle representing the agent's position. Safe from threads
     * @param key agent id to use as key in map
     * @param point agent's current coordinates
     */
    public void updateAgentPosition(Long key, Point2D point) {
        Platform.runLater(() -> {
                Circle circle = agentCircles.get(key);
                if (circle == null) {
                    circle = new Circle(AGENT_RADIUS, Color.TRANSPARENT);
                    circle.setStroke(Color.BROWN);
                    circle.setStrokeWidth(3);
                    agentCircles.put(key, circle);
                    graphGroup.getChildren().add(circle);
                }
                circle.setCenterX(point.getX() * SCALE);
                circle.setCenterY(point.getY() * SCALE);
                circle.setVisible(true);
        });
    }

    /**
     * Removes visual agent circle. Safe from threads
     * @param agentID unique agent identifier
     */
    public void removeAgentCircle(long agentID) {
        Platform.runLater(() -> {
            Circle circle = agentCircles.remove(agentID);
            if (circle != null) {
                graphGroup.getChildren().remove(circle);
            }
        });
    }
}
