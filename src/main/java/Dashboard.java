import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.stage.Stage;

public class Dashboard extends Application {

    private HospitalManager hospital;
    private boolean databaseReady;

    private final HeapView heapView = new HeapView();

    private final AnalyticsView analyticsView =
        new AnalyticsView();

    private HistoryView historyView;

    private final Label totalLabel = new Label("0");
    private final Label waitingLabel = new Label("0");
    private final Label criticalLabel = new Label("0");
    private final Label completedLabel = new Label("0");

    private final Label nextPatient =
        new Label("No waiting patients");

    private final Label status =
        new Label("System ready.");

    private final TableView<Patient> waitingTable =
        new TableView<>();

    private final TableView<Patient> historyTable =
        new TableView<>();

    @Override
    public void start(Stage stage) {
        try {
            hospital = new HospitalManager(true);
            databaseReady = true;
            historyView = new HistoryView(hospital);
        } catch (RuntimeException | LinkageError ex) {
            showDatabaseError(ex);
            javafx.application.Platform.exit();
            return;
        }
        status.setText("Database connected. Patient records restored.");

        BorderPane root = new BorderPane();

        root.getStyleClass().add("root-panel");

        Label title = new Label("SmartER");
        title.getStyleClass().add("brand");

        Label subtitle = new Label(
            "Emergency Management System"
        );

        subtitle.getStyleClass().add("subtitle");

        VBox header = new VBox(5, title, subtitle);

        header.getStyleClass().add("header");

        root.setTop(header);

        HBox statistics = new HBox(15);

        statistics.getChildren().addAll(
            createCard("Total Patients", totalLabel),
            createCard("Waiting Patients", waitingLabel),
            createCard("Critical Patients", criticalLabel),
            createCard("Completed", completedLabel)
        );

        criticalLabel.setStyle(
            "-fx-text-fill: #dc2626;"
        );

        completedLabel.setStyle(
            "-fx-text-fill: #059669;"
        );

        VBox registration = createRegistrationForm();

        setupTable(waitingTable);
        setupTable(historyTable);

        Label nextTitle = new Label("NEXT PATIENT");

        nextTitle.getStyleClass().add("section-title");

        nextPatient.getStyleClass().add("next-patient");

        Button treatButton =
            new Button("Treat Next Patient");

        treatButton.getStyleClass().add("success-button");

        treatButton.setMaxWidth(Double.MAX_VALUE);

        treatButton.setOnAction(e -> {

            try {
            Patient patient = hospital.treatNextPatient();

            if (patient == null) {

                status.setText("No waiting patients.");

            } else {

                status.setText(
                    patient.getName() + " completed."
                );
            }

            refresh();
            } catch (IllegalStateException ex) {
                showDatabaseError(ex);
            }
        });

        VBox nextCard = new VBox(
            12, nextTitle, nextPatient, treatButton
        );

        nextCard.getStyleClass().add("card");

        // Waiting patients and history tabs

        TabPane tabs = new TabPane();

        Tab waitingTab = new Tab(
            "Waiting Patients", waitingTable
        );

        Tab historyTab = new Tab(
            "Patient History", historyTable
        );

        // Live Min Heap

        ScrollPane heapScroll = new ScrollPane(heapView);

        heapScroll.setPannable(true);

        VBox.setVgrow(heapScroll, Priority.ALWAYS);

        Label heapTitle = new Label(
            "Binary Min Heap Visualization"
        );

        heapTitle.getStyleClass().add("section-title");

        Label heapDescription = new Label(
            "Root node represents the highest-priority patient."
        );

        heapDescription.setWrapText(true);

        Label criticalLegend = new Label("Critical (1)");

        criticalLegend.setStyle(
            "-fx-text-fill: #dc2626;"
        );

        Label urgentLegend = new Label("Urgent (2)");

        urgentLegend.setStyle(
            "-fx-text-fill: #d97706;"
        );

        Label normalLegend = new Label("Normal (3)");

        normalLegend.setStyle(
            "-fx-text-fill: #059669;"
        );

        HBox legend = new HBox(
            20,
            criticalLegend,
            urgentLegend,
            normalLegend
        );

        legend.setAlignment(Pos.CENTER);

        VBox heapPanel = new VBox(
            12,
            heapTitle,
            heapDescription,
            legend,
            heapScroll
        );

        heapPanel.setPadding(new Insets(15));

        Tab heapTab = new Tab(
            "Live Min Heap", heapPanel
        );

        // Linked List tab

        ScrollPane historyScroll =
            new ScrollPane(historyView);

        historyScroll.setFitToWidth(true);

        Tab linkedListTab = new Tab(
            "Linked List", historyScroll
        );

        // Performance Analytics tab

        ScrollPane analyticsScroll =
            new ScrollPane(analyticsView);

        analyticsScroll.setFitToWidth(true);

        Tab analyticsTab = new Tab(
            "Analytics", analyticsScroll
        );

        tabs.getTabs().addAll(
            waitingTab,
            historyTab,
            heapTab,
            linkedListTab,
            analyticsTab
        );

        tabs.setTabClosingPolicy(
            TabPane.TabClosingPolicy.UNAVAILABLE
        );

        VBox rightPanel = new VBox(
            15, nextCard, tabs
        );

        VBox.setVgrow(tabs, Priority.ALWAYS);

        HBox content = new HBox(
            20, registration, rightPanel
        );

        HBox.setHgrow(rightPanel, Priority.ALWAYS);

        VBox center = new VBox(
            20, statistics, content
        );

        center.setPadding(new Insets(20));

        VBox.setVgrow(content, Priority.ALWAYS);

        root.setCenter(center);

        status.getStyleClass().add("status-bar");

        status.setMaxWidth(Double.MAX_VALUE);

        root.setBottom(status);

        Scene scene = new Scene(root, 1350, 850);

        java.net.URL css =
            getClass().getResource("/style.css");

        if (css != null) {

            scene.getStylesheets().add(
                css.toExternalForm()
            );
        }

        stage.setTitle("SmartER Hospital System");

        stage.setMinWidth(1000);
        stage.setMinHeight(700);

        stage.setScene(scene);

        refresh();

        stage.show();
    }

    private VBox createCard(String title, Label value) {

        Label heading = new Label(title);

        heading.getStyleClass().add("stat-title");

        value.getStyleClass().add("stat-value");

        VBox card = new VBox(10, heading, value);

        card.getStyleClass().add("card");

        card.setMaxWidth(Double.MAX_VALUE);

        HBox.setHgrow(card, Priority.ALWAYS);

        return card;
    }

    private VBox createRegistrationForm() {

        Label title = new Label("Register Patient");

        title.getStyleClass().add("section-title");

        TextField nameField = new TextField();

        nameField.setPromptText("Full name");

        TextField ageField = new TextField();

        ageField.setPromptText("Age");

        ComboBox<String> priorityBox = new ComboBox<>();

        priorityBox.getItems().addAll(
            "1 - Critical",
            "2 - Urgent",
            "3 - Normal"
        );

        priorityBox.setValue("3 - Normal");

        priorityBox.setMaxWidth(Double.MAX_VALUE);

        Button registerButton =
            new Button("Register Patient");

        registerButton.setMaxWidth(Double.MAX_VALUE);

        registerButton.setOnAction(e -> {

            try {

                String name = nameField.getText();

                int age = Integer.parseInt(
                    ageField.getText().trim()
                );

                int priority = Integer.parseInt(
                    priorityBox.getValue().substring(0, 1)
                );

                Patient patient =
                    hospital.registerPatient(
                        name, age, priority
                    );

                status.setText(
                    "Registered: " + patient.getName()
                );

                nameField.clear();
                ageField.clear();

                refresh();

            } catch (IllegalArgumentException ex) {

                Alert alert = new Alert(
                    Alert.AlertType.ERROR
                );

                alert.setTitle("Input Error");

                alert.setHeaderText(
                    "Invalid patient data"
                );

                alert.setContentText(
                    "Enter a valid name and age (0-120)."
                );

                alert.showAndWait();
            } catch (IllegalStateException ex) {
                showDatabaseError(ex);
            }
        });

        Button demoButton =
            new Button("Load Demo Patients");

        demoButton.setMaxWidth(Double.MAX_VALUE);

        demoButton.setOnAction(e -> {
            try {

            hospital.registerPatient(
                "Ahmet Yilmaz", 35, 3
            );

            hospital.registerPatient(
                "Ayse Demir", 42, 1
            );

            hospital.registerPatient(
                "Mehmet Kaya", 28, 2
            );

            hospital.registerPatient(
                "Elif Celik", 24, 3
            );

            status.setText("Demo patients loaded.");
            refresh();
            } catch (IllegalStateException ex) {
                refresh();
                showDatabaseError(ex);
            }
        });

        Label information = new Label(
            "PRIORITY LEVELS\n\n" +
            "1 - Critical\n" +
            "2 - Urgent\n" +
            "3 - Normal\n\n" +
            "Patients with equal priority are " +
            "processed in arrival order."
        );

        information.setWrapText(true);

        information.setStyle(
            "-fx-text-fill: #64748b;"
        );

        VBox form = new VBox(
            12,
            title,
            new Label("Full Name"),
            nameField,
            new Label("Age"),
            ageField,
            new Label("Priority Level"),
            priorityBox,
            registerButton,
            new Separator(),
            demoButton,
            new Separator(),
            information
        );

        form.getStyleClass().add("card");

        form.setPrefWidth(270);
        form.setMinWidth(240);

        form.setAlignment(Pos.TOP_LEFT);

        return form;
    }

    private void setupTable(TableView<Patient> table) {

        TableColumn<Patient, String> idColumn =
            new TableColumn<>("ID");

        idColumn.setCellValueFactory(data ->
            new SimpleStringProperty(
                String.valueOf(data.getValue().getId())
            )
        );

        TableColumn<Patient, String> nameColumn =
            new TableColumn<>("Patient Name");

        nameColumn.setCellValueFactory(data ->
            new SimpleStringProperty(
                data.getValue().getName()
            )
        );

        TableColumn<Patient, String> ageColumn =
            new TableColumn<>("Age");

        ageColumn.setCellValueFactory(data ->
            new SimpleStringProperty(
                String.valueOf(data.getValue().getAge())
            )
        );

        TableColumn<Patient, String> priorityColumn =
            new TableColumn<>("Priority");

        priorityColumn.setCellValueFactory(data ->
            new SimpleStringProperty(
                priorityName(data.getValue().getPriority())
            )
        );

        priorityColumn.setCellFactory(column ->
            new TableCell<Patient, String>() {

                @Override
                protected void updateItem(
                    String item, boolean empty
                ) {

                    super.updateItem(item, empty);

                    setStyle("");

                    if (empty || item == null) {

                        setText(null);
                        return;
                    }

                    setText(item);

                    if (item.equals("Critical")) {

                        setStyle(
                            "-fx-text-fill: #dc2626;" +
                            "-fx-font-weight: bold;"
                        );

                    } else if (item.equals("Urgent")) {

                        setStyle(
                            "-fx-text-fill: #d97706;" +
                            "-fx-font-weight: bold;"
                        );

                    } else {

                        setStyle(
                            "-fx-text-fill: #059669;"
                        );
                    }
                }
            }
        );

        idColumn.setPrefWidth(60);
        nameColumn.setPrefWidth(230);
        ageColumn.setPrefWidth(80);
        priorityColumn.setPrefWidth(130);

        idColumn.setSortable(false);
        nameColumn.setSortable(false);
        ageColumn.setSortable(false);
        priorityColumn.setSortable(false);

        table.getColumns().addAll(
            idColumn,
            nameColumn,
            ageColumn,
            priorityColumn
        );

        table.setColumnResizePolicy(
            TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        table.setPlaceholder(
            new Label("No patient records.")
        );
    }

    private String priorityName(int priority) {

        switch (priority) {

            case 1:
                return "Critical";

            case 2:
                return "Urgent";

            default:
                return "Normal";
        }
    }

    private void refresh() {

        totalLabel.setText(
            String.valueOf(hospital.getTotalCount())
        );

        waitingLabel.setText(
            String.valueOf(hospital.getWaitingCount())
        );

        criticalLabel.setText(
            String.valueOf(hospital.getCriticalCount())
        );

        completedLabel.setText(
            String.valueOf(hospital.getCompletedCount())
        );

        waitingTable.getItems().setAll(
            hospital.getWaitingPatients()
        );

        historyTable.getItems().setAll(
            hospital.getCompletedPatients()
        );

        heapView.drawHeap(
            hospital.getHeapSnapshot()
        );

        historyView.refresh();

        Patient next = hospital.getNextPatient();

        if (next == null) {

            nextPatient.setText(
                "No waiting patients"
            );

            nextPatient.setStyle(
                "-fx-text-fill: #64748b;"
            );

        } else {

            nextPatient.setText(
                next.getName() + " | " +
                priorityName(next.getPriority())
            );

            String color;

            if (next.getPriority() == 1) {

                color = "#dc2626";

            } else if (next.getPriority() == 2) {

                color = "#d97706";

            } else {

                color = "#059669";
            }

            nextPatient.setStyle(
                "-fx-text-fill: " + color + ";"
            );
        }
    }

    private void showDatabaseError(Throwable ex) {
        status.setText("Database operation failed.");
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Database Error");
        alert.setHeaderText("SmartER database operation failed");
        alert.setContentText("Check PostgreSQL and the database password. "
            + "If an operation failed, restart SmartER before retrying.");
        ex.printStackTrace();
        alert.showAndWait();
    }

    @Override
    public void stop() {
        if (databaseReady) {
            DatabaseManager.shutdown();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
