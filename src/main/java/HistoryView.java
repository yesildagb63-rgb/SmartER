
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HistoryView extends VBox {

    private final ApiClient api = new ApiClient();

    private final ExecutorService executor =
        Executors.newSingleThreadExecutor(r -> {

            Thread thread = new Thread(
                r, "SmartER-Search-Worker"
            );

            thread.setDaemon(true);

            return thread;
        });

    private final HBox nodes = new HBox(12);

    private final Label result =
        new Label("Enter a patient ID to search.");

    private final Label countLabel =
        new Label("Completed Patients: 0");

    private final Label pageLabel =
        new Label("Page 1");

    private final Button searchButton =
        new Button("Search");

    private boolean closed = false;

    public HistoryView() {

        setPadding(new Insets(15));
        setSpacing(15);

        Label title = new Label(
            "Linked List - Patient History"
        );

        title.getStyleClass().add("section-title");

        TextField searchField = new TextField();

        searchField.setPromptText("Patient ID");

        searchButton.setOnAction(e -> {

            try {

                int id = Integer.parseInt(
                    searchField.getText().trim()
                );

                if (id <= 0) {

                    throw new NumberFormatException();
                }

                searchPatient(id);

            } catch (NumberFormatException ex) {

                result.setText(
                    "Please enter a valid patient ID."
                );
            }
        });

        searchField.setOnAction(
            e -> searchButton.fire()
        );

        HBox searchPanel = new HBox(
            10, searchField, searchButton
        );

        HBox.setHgrow(
            searchField, Priority.ALWAYS
        );

        result.setWrapText(true);

        result.setStyle(
            "-fx-background-color: white;" +
            "-fx-padding: 15;" +
            "-fx-background-radius: 8;"
        );

        result.setMaxWidth(Double.MAX_VALUE);

        nodes.setAlignment(Pos.CENTER_LEFT);

        nodes.setPadding(new Insets(15));

        ScrollPane scroll = new ScrollPane(nodes);

        scroll.setPannable(true);
        scroll.setFitToHeight(true);
        scroll.setPrefHeight(160);

        Label complexity = new Label(
            "Linked List Operations\n\n" +
            "Add Patient: O(1)\n" +
            "Search Patient: O(n)\n" +
            "Delete Patient: O(n)\n" +
            "Space Complexity: O(n)\n\n" +
            "Hash Table Search\n\n" +
            "Average Search: O(1)\n" +
            "Worst Case: O(n)\n\n" +
            "Global search uses the server Hash Table.\n" +
            "Visualization displays the current history page."
        );

        complexity.setWrapText(true);

        getChildren().addAll(
            title,
            countLabel,
            pageLabel,
            new Label("Global Patient Search"),
            searchPanel,
            result,
            new Separator(),
            new Label("Live Linked List"),
            scroll,
            complexity
        );
    }

    private void searchPatient(int id) {

        if (closed) {
            return;
        }

        searchButton.setDisable(true);

        result.setText(
            "Searching server Hash Table..."
        );

        executor.submit(() -> {

            try {

                long start = System.nanoTime();

                Patient patient =
                    api.searchPatientFast(id);

                double elapsed =
                    (System.nanoTime() - start)
                    / 1_000_000.0;

                Platform.runLater(() -> {

                    if (closed) {
                        return;
                    }

                    if (patient == null) {

                        result.setText(
                            "Patient not found."
                        );

                    } else {

                        result.setText(
                            "Patient found!\n" +
                            "ID: " + patient.getId() +
                            "\nName: " + patient.getName() +
                            "\nAge: " + patient.getAge() +
                            "\nPriority: " +
                            patient.getPriority()
                        );
                    }

                    result.setText(
                        result.getText() +
                        "\nSearch method: Server Hash Table" +
                        "\nRequest time: " +
                        String.format("%.3f", elapsed) +
                        " ms"
                    );

                    searchButton.setDisable(false);
                });

            } catch (RuntimeException ex) {

                Platform.runLater(() -> {

                    if (closed) {
                        return;
                    }

                    result.setText(
                        "Search failed: " +
                        ex.getMessage()
                    );

                    searchButton.setDisable(false);
                });
            }
        });
    }

    public void refresh(Patient[] patients) {

        render(
            patients,
            patients.length,
            0,
            patients.length
        );
    }

    public void refresh(ApiClient.PatientPage page) {

        render(
            page.patients(),
            page.totalElements(),
            page.page(),
            page.size()
        );
    }

    private void render(
        Patient[] patients,
        int total,
        int page,
        int pageSize
    ) {

        nodes.getChildren().clear();

        countLabel.setText(
            "Completed Patients: " + total
        );

        pageLabel.setText(
            "History Page: " + (page + 1) +
            " | Displayed: " + patients.length
        );

        if (patients.length == 0) {

            nodes.getChildren().add(
                new Label(
                    total == 0
                    ? "Linked List is empty."
                    : "No records on this page."
                )
            );

            return;
        }

        nodes.getChildren().add(
            new Label(
                page == 0
                ? "HEAD ->"
                : "... ->"
            )
        );

        int count = Math.min(
            patients.length, 50
        );

        for (int i = 0; i < count; i++) {

            Patient patient = patients[i];

            Label id = new Label(
                "ID: " + patient.getId()
            );

            Label name = new Label(
                patient.getName()
            );

            Label state = new Label("Completed");

            state.setStyle(
                "-fx-text-fill: #059669;"
            );

            VBox node = new VBox(
                5, id, name, state
            );

            node.setAlignment(Pos.CENTER);

            node.setMinWidth(130);

            node.setStyle(
                "-fx-background-color: #ecfdf5;" +
                "-fx-border-color: #059669;" +
                "-fx-border-radius: 8;" +
                "-fx-background-radius: 8;" +
                "-fx-padding: 12;"
            );

            nodes.getChildren().addAll(
                node, new Label("->")
            );
        }

        long displayedUntil =
            (long) page * pageSize + count;

        long remaining = Math.max(
            0, total - displayedUntil
        );

        if (remaining > 0) {

            nodes.getChildren().add(
                new Label(
                    "... " + remaining +
                    " more nodes -> NULL"
                )
            );

        } else {

            nodes.getChildren().add(
                new Label("NULL")
            );
        }
    }

    public void shutdown() {

        closed = true;

        executor.shutdownNow();
    }
}
