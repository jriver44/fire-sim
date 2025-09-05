package ui;

import sim.LogEntry;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import javafx.geometry.Pos;

import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.BorderPane;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import javafx.application.Platform;

import javafx.scene.control.TableView;


/**
 * LogPanel is a UI component that displays simulation log messages in a read-only text box. It provides thread-safe methods
 * to append and clear log-entries on the main UI thread.
 */
public class LogPanel extends BorderPane {
    // Text area and listener list for log message display
    TableView<LogEntry> table;
    private final ObservableList<LogEntry> data;


    /**
     * Constructs a new log panel that is non-editable, and utilizes a table format. Also sets max width of
     * log panel and its columns in constructor. Only displays agent creation and initial location per rubric.
     */
    public LogPanel() {
        // Construct initial table
        data = FXCollections.observableArrayList();
        table = new TableView<>(data);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setEditable(false);

        // Agent ID column
        TableColumn<LogEntry, Long> idCol = new TableColumn<>("Agent ID");
        idCol.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().agentId()));
        idCol.setMinWidth(80);

        // Agent Creation location column (x,y) formatted
        TableColumn<LogEntry, String> locationCol = new TableColumn<>("Created At (x, y)");
        locationCol.setCellValueFactory(cell -> new SimpleStringProperty(
                String.format("(%d,%d)",
                        Math.round(cell.getValue().location().getX()),
                        Math.round(cell.getValue().location().getY()))));

        locationCol.setMinWidth(120);

        // Finish constructing table
        table.getColumns().addAll(idCol, locationCol);
        Label logDisplay = new Label("Base Station Log");
        BorderPane.setAlignment(logDisplay, Pos.CENTER);
        logDisplay.setFont(Font.font("System", FontWeight.BOLD, 16));

        setTop(logDisplay);
        setCenter(table);
        setPrefWidth(220);
    }


    public void appendLog(LogEntry entry) {
        Platform.runLater(() ->
                data.add(entry));
    }

    /**
     * Clears all log messages from the log panel when simulation is reset
     */
    public void clear() {
        Platform.runLater(data::clear);
    }
}
