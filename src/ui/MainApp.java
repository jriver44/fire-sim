package ui;

import io.*;
import model.*;
import sim.*;

import javafx.application.Application;
import javafx.application.Platform;

import javafx.geometry.Insets;
import javafx.geometry.Pos;

import java.io.File;
import java.io.IOException;

import java.nio.file.Path;

import java.util.*;

import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;

import javafx.stage.FileChooser;
import javafx.stage.Stage;

/**
 * MainApp is the entry point for the Wireless Mobile Fire Monitoring simulation. It handles the configuration for loading,
 * UI setup, the simulation cycle, and event dispatching.
 */
public class MainApp extends Application {
    // User chosen configuration path
    private Path configPath;
    // The simulation context. I.e. nodes, agents, and event bus
    private SimulationContext context;
    // Thread for handling UI events from the bus
    private Thread uiBusThread;
    // Multiple event handlers that can handle a situation
    private CombinedEventHandler eventHandler;
    // UI table for base log entries
    private LogPanel logPanel;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        // Obtain the configuration path
        configPath = chooseConfigPath(stage);

        // Shutdown if no config path is given
        if (configPath == null) {
            Platform.exit();
            return;
        }

        // Load sensor network
        SensorNetwork network;
        try {
            network = Loader.load(configPath);
        } catch (IOException | IllegalStateException e) {
            // Abort startup otherwise
            System.out.println("Failed to load configuration: " + e.getMessage());
            return;
        }

        // Create simulation context and UI panels
        context = new SimulationContext(network);
        // UI components
        GraphPane graphPane = new GraphPane(network);
        logPanel = new  LogPanel();

        // Create reset button
        Button resetButton = new Button("⟲ Reset");

        // Create the main UI layout
        BorderPane root = new BorderPane();

        // Reset button action, reinitialize the simulation
        resetButton.setOnAction(e -> {
            try {
                resetSimulation(root, logPanel, configPath);
            } catch (IOException | InterruptedException ex) {
                throw new RuntimeException(ex);
            }
        });

        // Top UI control bar setup
        HBox controls = new HBox(resetButton);
        controls.setAlignment(Pos.CENTER);
        controls.setPadding(new Insets(5));

        // Add components to root
        root.setTop(controls);
        root.setCenter(graphPane);
        root.setBottom(logPanel);

        // Highlight nodes near fire on startup
        network.getNodes().forEach(node -> {
            if (node.isNearFire()) {
                enqueueColor(node, Color.YELLOW);
            }
        });

        // JavaFX scene initialization
        Scene scene = new Scene(root, 1200, 800);
        stage.setScene(scene);
        stage.setTitle("Wireless Sensor Network");
        stage.show();

        // Start sensor node threads
        for (Node node : network.getNodes()) {
            context.getExecutor().submit(new SensorNode(node, context));
        }
        // Add initial scout agent at base station
        try {
            context.addAgent(new Agent(network.getBaseStation(), Agent.Role.SCOUT, context, false));
        } catch (InterruptedException ie) {
            showErrorAndExit("Interrupted while spawning initial agent: " + ie.getMessage());
            return;
        }

        // Daemon (UI handling) thread that listens for simulation events
        eventHandler = new CombinedEventHandler(graphPane, logPanel, context.getBus(), context.getBaseStation().getPoint());
        uiBusThread = new Thread(eventHandler);
        uiBusThread.setDaemon(true);
        uiBusThread.start();
    }

    /**
     * Called when application needs to shut down. Shuts down threads and executor.
     */
    @Override
    public void stop() {
        // Interrupt UI thread
        if (uiBusThread != null && uiBusThread.isAlive()) {
            uiBusThread.interrupt();
        }
        // Shut down executor
        if (context != null) {
            context.getExecutor().shutdownNow();
        }
    }

    /**
     * Try CLI argument first otherwise it will open a FileChooser for the user.
     * @param owner Stage that will be used for FileChooser
     * @return Path to the file desired
     */
    private Path chooseConfigPath(Stage owner) {
        List<String> params = getParameters().getRaw();

        // Use first CLI argument if it is provided
        if (!params.isEmpty()) {
            return Path.of(params.getFirst());
        }

        // Otherwise we open the GUI file chooser
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select network configuration file");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text files", "*.txt", "*.*"));

        // Start in default example_config directory if present
        File defaultDirectory = new File("example_config");
        if (defaultDirectory.isDirectory()) {
            chooser.setInitialDirectory(defaultDirectory);
        }
        // Return chosen File from Path provided
        File chosen = chooser.showOpenDialog(owner);
        return (chosen != null) ? chosen.toPath() : null;
    }

    /**
     * Enqueues a color change event for the given node to the simulation bus.
     * @param node the sensor node whose color needs to change
     * @param color new JavaFX color
     */
    private void enqueueColor(Node node, Color color) {
        try {
            context.getBus().put(new SimulationEvent(
                    SimulationEvent.EventType.NODE_STATE_CHANGE,
                    new Object[] {
                            node.getPoint(),
                            color
                    }
            ));
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Display error alert and shut down application
     * @param message String error message to be displayed
     */
    private void showErrorAndExit(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message);
        alert.setHeaderText("Configuration Error");
        alert.showAndWait();
        Platform.exit();
    }

    /**
     * Resets the simulation. Reloads configuration files, resets UI, and restarts threads.
     *
     * @param root       main BorderPane layout for the GUI
     * @param logPanel   pane for displaying the simulation log
     * @param configPath panel showing simulation logic
     */
    private void resetSimulation(BorderPane root, LogPanel logPanel, Path configPath) throws IOException, InterruptedException {
        // Kill UI event thread and simulation bus
        if (uiBusThread != null && uiBusThread.isAlive()) {
            uiBusThread.interrupt();
        }
        if (context != null) {
            context.getExecutor().shutdownNow();
        }

        eventHandler.setRunning(false);

        // Establish a new sensor network from the loader
        SensorNetwork network;

        try {
            network = Loader.load(configPath);
        } catch (IOException | IllegalStateException e) {
            showErrorAndExit("Failed to reload configuration: " + e.getMessage());
            return;
        }

        // Reinitialized simulation context and UI components
        context = new SimulationContext(network);
        GraphPane graphPane = new GraphPane(network);
        root.setCenter(graphPane);
        logPanel.clear();
        root.setBottom(logPanel);

        // Re queues the colors for nodes and restarts all sensor threads
        network.getNodes().forEach(n -> enqueueColor(n, n.getColor()));
        network.getNodes().forEach(n -> context.getExecutor().submit(new SensorNode(n, context)));

        // Re add the initial scout agent
        try {
            context.addAgent(new Agent(network.getBaseStation(), Agent.Role.SCOUT, context, false));
        } catch (InterruptedException ie) {
            showErrorAndExit("Interrupted while spawning initial agent: " + ie.getMessage());
            return;
        }

        // Restart UI event handler thread
        eventHandler = new CombinedEventHandler(graphPane, logPanel, context.getBus(), network.getBaseStation().getPoint());
        uiBusThread = new Thread(eventHandler);
        uiBusThread.setDaemon(true);
        uiBusThread.start();
    }
}
