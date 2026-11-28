
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class HistoryView extends VBox {

    private final HospitalManager hospital;

    private final HBox nodes = new HBox(12);

    private final Label result =
        new Label("Enter a patient ID to search.");

    private final Label countLabel =
        new Label("Completed Patients: 0");

    public HistoryView(HospitalManager hospital) {

        this.hospital = hospital;

        setPadding(new Insets(15));
        setSpacing(15);

        Label title = new Label(
            "Linked List - Patient History"
        );

        title.getStyleClass().add("section-title");

        TextField searchField = new TextField();

        searchField.setPromptText("Patient ID");

        Button searchButton = new Button("Search");

        searchButton.setOnAction(e -> {

            try {

                int id = Integer.parseInt(
                    searchField.getText().trim()
                );

                long start = System.nanoTime();

                Patient patient = hospital.searchPatient(id);

                long end = System.nanoTime();

                if (patient == null) {

                    result.setText("Patient not found.");

                } else {

                    result.setText(
                        "Patient found!\n" +
                        "ID: " + patient.getId() + "\n" +
                        "Name: " + patient.getName() + "\n" +
                        "Age: " + patient.getAge() + "\n" +
                        "Priority: " + patient.getPriority() +
                        "\nStatus: Completed"
                    );
                }

                result.setText(
                    result.getText() +
                    "\nSearch time: " +
                    (end - start) + " ns"
                );

            } catch (NumberFormatException ex) {

                result.setText(
                    "Please enter a valid patient ID."
                );
            }
        });

        searchField.setOnAction(e -> searchButton.fire());

        HBox searchPanel = new HBox(
            10, searchField, searchButton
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
            "Space Complexity: O(n)"
        );

        getChildren().addAll(
            title,
            countLabel,
            searchPanel,
            result,
            new Separator(),
            new Label("Live Linked List"),
            scroll,
            complexity
        );

        refresh();
    }

    public void refresh() {

        nodes.getChildren().clear();

        Patient[] patients =
            hospital.getCompletedPatients();

        countLabel.setText(
            "Completed Patients: " + patients.length
        );

        if (patients.length == 0) {

            nodes.getChildren().add(
                new Label("Linked List is empty.")
            );

            return;
        }

        nodes.getChildren().add(new Label("HEAD ->"));

        int count = Math.min(patients.length, 50);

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
                node,
                new Label("->")
            );
        }

        if (patients.length > 50) {

            nodes.getChildren().add(
                new Label(
                    "... " + (patients.length - 50) +
                    " more nodes -> NULL"
                )
            );

        } else {

            nodes.getChildren().add(new Label("NULL"));
        }
    }
}
