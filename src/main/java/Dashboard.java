
import javafx.application.Application;
import javafx.application.Platform;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;

import javafx.geometry.Insets;
import javafx.geometry.Pos;

import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import javafx.beans.property.SimpleStringProperty;

import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;

public class Dashboard extends Application {

    private static final int PAGE_SIZE = 50;

    private final ApiClient api =
        new ApiClient();

    private final ExecutorService executor =
        Executors.newSingleThreadExecutor(r -> {

            Thread thread = new Thread(
                r, "SmartER-API-Worker"
            );

            thread.setDaemon(true);

            return thread;
        });

    private final HeapView heapView =
        new HeapView();

    private final AnalyticsView analyticsView =
        new AnalyticsView();

    private final HistoryView historyView =
        new HistoryView();

    private final Label totalLabel =
        new Label("0");

    private final Label waitingLabel =
        new Label("0");

    private final Label criticalLabel =
        new Label("0");

    private final Label completedLabel =
        new Label("0");

    private final Label connectionLabel =
        new Label("CONNECTING...");

    private final Label nextPatient =
        new Label("No waiting patients");

    private final Label status =
        new Label("Connecting to SmartER Server...");

    private final Label revisionLabel =
        new Label("Revision: 0");

    private final Label waitingPageLabel =
        new Label("Page 1");

    private final Label completedPageLabel =
        new Label("Page 1");

    private final TableView<Patient> waitingTable =
        new TableView<>();

    private final TableView<Patient> historyTable =
        new TableView<>();

    private final Button registerButton =
        new Button("Register Patient");

    private final Button treatButton =
        new Button("Treat Next Patient");

    private final Button demoButton =
        new Button("Load Demo Patients");

    private final Button refreshButton =
        new Button("Refresh");

    private final Button waitingPrevious =
        new Button("Previous");

    private final Button waitingNext =
        new Button("Next");

    private final Button completedPrevious =
        new Button("Previous");

    private final Button completedNext =
        new Button("Next");

    private WebSocketClient webSocket;

    private Timeline refreshTimer;

    private boolean busy = false;

    private boolean refreshPending = false;

    private boolean serverOnline = false;

    private boolean closing = false;

    private long lastRefreshTime = 0;

    private int waitingPage = 0;

    private int completedPage = 0;

    private boolean waitingHasNext = false;

    private boolean completedHasNext = false;

    private Patient displayedNextPatient;

    @Override
    public void start(Stage stage) {

        BorderPane root = new BorderPane();

        root.getStyleClass().add("root-panel");

        Label title = new Label("SmartER");

        title.getStyleClass().add("brand");

        Label subtitle = new Label(
            "Emergency Management System | SmartER 2.1"
        );

        subtitle.getStyleClass().add("subtitle");

        VBox brand = new VBox(
            5, title, subtitle
        );

        Region spacer = new Region();

        HBox.setHgrow(
            spacer, Priority.ALWAYS
        );

        connectionLabel.setStyle(
            "-fx-text-fill: #f59e0b;" +
            "-fx-font-weight: bold;"
        );

        revisionLabel.setStyle(
            "-fx-text-fill: #94a3b8;"
        );

        HBox header = new HBox(
            15,
            brand,
            spacer,
            revisionLabel,
            connectionLabel,
            refreshButton
        );

        header.setAlignment(Pos.CENTER_LEFT);

        header.getStyleClass().add("header");

        root.setTop(header);

        refreshButton.setOnAction(
            e -> refresh()
        );

        HBox statistics = new HBox(
            15,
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

        VBox registration =
            createRegistrationForm();

        setupTable(waitingTable);

        setupTable(historyTable);

        setupPagination();

        Label nextTitle =
            new Label("NEXT PATIENT");

        nextTitle.getStyleClass().add(
            "section-title"
        );

        nextPatient.getStyleClass().add(
            "next-patient"
        );

        treatButton.getStyleClass().add(
            "success-button"
        );

        treatButton.setMaxWidth(
            Double.MAX_VALUE
        );

        treatButton.setOnAction(e -> {

            if (displayedNextPatient == null) {

                status.setText(
                    "No waiting patients."
                );

                return;
            }

            int expectedId =
                displayedNextPatient.getId();

            execute(client -> {

                Patient patient =
                    client.treatNextPatient(
                        expectedId
                    );

                return "Completed: #" +
                    patient.getId() + " - " +
                    patient.getName();
            });
        });

        VBox nextCard = new VBox(
            12,
            nextTitle,
            nextPatient,
            treatButton
        );

        nextCard.getStyleClass().add("card");

        TabPane tabs = new TabPane();

        VBox waitingPanel =
            createTablePanel(
                waitingTable,
                waitingPrevious,
                waitingNext,
                waitingPageLabel
            );

        VBox completedPanel =
            createTablePanel(
                historyTable,
                completedPrevious,
                completedNext,
                completedPageLabel
            );

        Tab waitingTab = new Tab(
            "Waiting Patients",
            waitingPanel
        );

        Tab historyTab = new Tab(
            "Patient History",
            completedPanel
        );

        ScrollPane heapScroll =
            new ScrollPane(heapView);

        heapScroll.setPannable(true);

        VBox.setVgrow(
            heapScroll, Priority.ALWAYS
        );

        Label heapTitle = new Label(
            "Binary Min Heap Visualization"
        );

        heapTitle.getStyleClass().add(
            "section-title"
        );

        Label heapDescription = new Label(
            "Root = highest-priority patient. " +
            "Showing up to 31 heap nodes."
        );

        heapDescription.setWrapText(true);

        Label criticalLegend =
            new Label("Critical (1)");

        criticalLegend.setStyle(
            "-fx-text-fill: #dc2626;"
        );

        Label urgentLegend =
            new Label("Urgent (2)");

        urgentLegend.setStyle(
            "-fx-text-fill: #d97706;"
        );

        Label normalLegend =
            new Label("Normal (3)");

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

        heapPanel.setPadding(
            new Insets(15)
        );

        Tab heapTab = new Tab(
            "Live Min Heap", heapPanel
        );

        ScrollPane historyScroll =
            new ScrollPane(historyView);

        historyScroll.setFitToWidth(true);

        Tab linkedListTab = new Tab(
            "Linked List", historyScroll
        );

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

        VBox.setVgrow(
            tabs, Priority.ALWAYS
        );

        HBox content = new HBox(
            20, registration, rightPanel
        );

        HBox.setHgrow(
            rightPanel, Priority.ALWAYS
        );

        VBox center = new VBox(
            20, statistics, content
        );

        center.setPadding(
            new Insets(20)
        );

        VBox.setVgrow(
            content, Priority.ALWAYS
        );

        root.setCenter(center);

        status.getStyleClass().add(
            "status-bar"
        );

        status.setMaxWidth(
            Double.MAX_VALUE
        );

        root.setBottom(status);

        Scene scene = new Scene(
            root, 1350, 850
        );

        java.net.URL css =
            getClass().getResource("/style.css");

        if (css != null) {

            scene.getStylesheets().add(
                css.toExternalForm()
            );
        }

        stage.setTitle(
            "SmartER 2.1 - Real-Time Client"
        );

        stage.setMinWidth(1000);

        stage.setMinHeight(700);

        stage.setScene(scene);

        setBusy(false);

        stage.show();

        startWebSocket();

        startFallbackTimer();

        refresh();
    }

    private VBox createTablePanel(
        TableView<Patient> table,
        Button previous,
        Button next,
        Label pageLabel
    ) {

        Region spacer1 = new Region();

        Region spacer2 = new Region();

        HBox.setHgrow(
            spacer1, Priority.ALWAYS
        );

        HBox.setHgrow(
            spacer2, Priority.ALWAYS
        );

        HBox pagination = new HBox(
            12,
            previous,
            spacer1,
            pageLabel,
            spacer2,
            next
        );

        pagination.setAlignment(
            Pos.CENTER
        );

        pagination.setPadding(
            new Insets(10)
        );

        VBox panel = new VBox(
            8, table, pagination
        );

        VBox.setVgrow(
            table, Priority.ALWAYS
        );

        return panel;
    }

    private void setupPagination() {

        waitingPrevious.setOnAction(e -> {

            if (!busy && waitingPage > 0) {

                waitingPage--;

                refresh();
            }
        });

        waitingNext.setOnAction(e -> {

            if (!busy && waitingHasNext) {

                waitingPage++;

                refresh();
            }
        });

        completedPrevious.setOnAction(e -> {

            if (!busy && completedPage > 0) {

                completedPage--;

                refresh();
            }
        });

        completedNext.setOnAction(e -> {

            if (!busy && completedHasNext) {

                completedPage++;

                refresh();
            }
        });
    }

    private void startWebSocket() {

        webSocket = new WebSocketClient(

            () -> Platform.runLater(() -> {

                if (!closing) {

                    refresh();
                }
            }),

            connectionStatus ->
                Platform.runLater(() -> {

                    if (!closing) {

                        updateConnectionLabel();
                    }
                })
        );

        webSocket.start();
    }

    private void startFallbackTimer() {

        refreshTimer = new Timeline(

            new KeyFrame(
                Duration.seconds(3),
                e -> {

                    if (closing || busy) {

                        return;
                    }

                    boolean live =
                        webSocket != null
                        && webSocket.isConnected();

                    long elapsed =
                        System.currentTimeMillis()
                        - lastRefreshTime;

                    if (!live
                        || !serverOnline
                        || elapsed >= 30000) {

                        refresh();
                    }
                }
            )
        );

        refreshTimer.setCycleCount(
            Timeline.INDEFINITE
        );

        refreshTimer.play();
    }

    private void updateConnectionLabel() {

        boolean live =
            webSocket != null
            && webSocket.isConnected();

        String text;

        String color;

        if (serverOnline && live) {

            text = "LIVE CONNECTION";

            color = "#22c55e";

        } else if (serverOnline) {

            text = "HTTP FALLBACK";

            color = "#f59e0b";

        } else if (live) {

            text = "SYNCHRONIZING...";

            color = "#f59e0b";

        } else {

            text = "RECONNECTING...";

            color = "#ef4444";
        }

        connectionLabel.setText(text);

        connectionLabel.setStyle(
            "-fx-text-fill: " + color + ";" +
            "-fx-font-weight: bold;"
        );
    }

    private VBox createCard(
        String title, Label value
    ) {

        Label heading = new Label(title);

        heading.getStyleClass().add(
            "stat-title"
        );

        value.getStyleClass().add(
            "stat-value"
        );

        VBox card = new VBox(
            10, heading, value
        );

        card.getStyleClass().add("card");

        card.setMaxWidth(
            Double.MAX_VALUE
        );

        HBox.setHgrow(
            card, Priority.ALWAYS
        );

        return card;
    }

    private VBox createRegistrationForm() {

        Label title =
            new Label("Register Patient");

        title.getStyleClass().add(
            "section-title"
        );

        TextField nameField =
            new TextField();

        nameField.setPromptText(
            "Full name"
        );

        TextField ageField =
            new TextField();

        ageField.setPromptText("Age");

        ComboBox<String> priorityBox =
            new ComboBox<>();

        priorityBox.getItems().addAll(
            "1 - Critical",
            "2 - Urgent",
            "3 - Normal"
        );

        priorityBox.setValue(
            "3 - Normal"
        );

        priorityBox.setMaxWidth(
            Double.MAX_VALUE
        );

        registerButton.setMaxWidth(
            Double.MAX_VALUE
        );

        registerButton.setOnAction(e -> {

            try {

                String name =
                    nameField.getText().trim();

                int age = Integer.parseInt(
                    ageField.getText().trim()
                );

                int priority = Integer.parseInt(
                    priorityBox.getValue()
                        .substring(0, 1)
                );

                if (name.isBlank()
                    || name.length() > 150
                    || age < 0
                    || age > 120) {

                    throw new IllegalArgumentException();
                }

                execute(client -> {

                    Patient patient =
                        client.registerPatient(
                            name,
                            age,
                            priority
                        );

                    Platform.runLater(() -> {

                        nameField.clear();

                        ageField.clear();
                    });

                    return "Registered: #" +
                        patient.getId() + " - " +
                        patient.getName();
                });

            } catch (IllegalArgumentException ex) {

                Alert alert =
                    new Alert(
                        Alert.AlertType.ERROR
                    );

                alert.setHeaderText(
                    "Invalid patient data"
                );

                alert.setContentText(
                    "Enter a valid name and age (0-120)."
                );

                alert.showAndWait();
            }
        });

        demoButton.setMaxWidth(
            Double.MAX_VALUE
        );

        demoButton.setOnAction(e -> {

            execute(client -> {

                client.registerPatient(
                    "Demo Patient A", 35, 3
                );

                client.registerPatient(
                    "Demo Patient B", 42, 1
                );

                client.registerPatient(
                    "Demo Patient C", 28, 2
                );

                client.registerPatient(
                    "Demo Patient D", 24, 3
                );

                return "Four demo patients registered.";
            });
        });

        Label information = new Label(
            "PRIORITY RULES\n\n" +
            "1 - Critical\n" +
            "2 - Urgent\n" +
            "3 - Normal\n\n" +
            "Equal priorities follow arrival order.\n\n" +
            "PERFORMANCE OPTIMIZATION\n\n" +
            "50 patients per page\n" +
            "Top-K heap extraction\n" +
            "Global Hash Table search\n" +
            "Safe patient treatment\n\n" +
            "REAL-TIME SYNCHRONIZATION\n\n" +
            "WebSocket live updates\n" +
            "HTTP fallback: 3 seconds\n" +
            "Safety refresh: 30 seconds\n\n" +
            "Educational simulation only."
        );

        information.setWrapText(true);

        VBox form = new VBox(
            12,
            title,
            new Label("Patient Name"),
            nameField,
            new Label("Age"),
            ageField,
            new Label("Priority"),
            priorityBox,
            registerButton,
            new Separator(),
            demoButton,
            new Separator(),
            information
        );

        form.getStyleClass().add("card");

        form.setPrefWidth(280);

        form.setMinWidth(260);

        return form;
    }

    private void setupTable(
        TableView<Patient> table
    ) {

        TableColumn<Patient, String> idColumn =
            new TableColumn<>("ID");

        idColumn.setCellValueFactory(data ->
            new SimpleStringProperty(
                String.valueOf(
                    data.getValue().getId()
                )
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
                String.valueOf(
                    data.getValue().getAge()
                )
            )
        );

        TableColumn<Patient, String> priorityColumn =
            new TableColumn<>("Priority");

        priorityColumn.setCellValueFactory(data ->
            new SimpleStringProperty(
                priorityName(
                    data.getValue().getPriority()
                )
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

                    String color = switch (item) {

                        case "Critical" -> "#dc2626";

                        case "Urgent" -> "#d97706";

                        default -> "#059669";
                    };

                    setStyle(
                        "-fx-text-fill: " + color +
                        ";-fx-font-weight: bold;"
                    );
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

        return switch (priority) {

            case 1 -> "Critical";

            case 2 -> "Urgent";

            default -> "Normal";
        };
    }

    private ApiClient.PagedHospitalSnapshot loadSnapshot(
        int requestedWaitingPage,
        int requestedCompletedPage
    ) {

        ApiClient.PagedHospitalSnapshot snapshot =
            api.getPagedSnapshot(
                requestedWaitingPage,
                requestedCompletedPage,
                PAGE_SIZE
            );

        int validWaitingPage = Math.min(
            requestedWaitingPage,
            Math.max(
                0,
                snapshot.waiting().totalPages() - 1
            )
        );

        int validCompletedPage = Math.min(
            requestedCompletedPage,
            Math.max(
                0,
                snapshot.completed().totalPages() - 1
            )
        );

        if (validWaitingPage != requestedWaitingPage
            || validCompletedPage
                != requestedCompletedPage) {

            snapshot = api.getPagedSnapshot(
                validWaitingPage,
                validCompletedPage,
                PAGE_SIZE
            );
        }

        return snapshot;
    }

    private void applySnapshot(
        ApiClient.PagedHospitalSnapshot snapshot
    ) {

        ApiClient.Statistics stats =
            snapshot.statistics();

        totalLabel.setText(
            String.valueOf(stats.total())
        );

        waitingLabel.setText(
            String.valueOf(stats.waiting())
        );

        criticalLabel.setText(
            String.valueOf(stats.critical())
        );

        completedLabel.setText(
            String.valueOf(stats.completed())
        );

        revisionLabel.setText(
            "Revision: " + snapshot.revision()
        );

        ApiClient.PatientPage waiting =
            snapshot.waiting();

        ApiClient.PatientPage completed =
            snapshot.completed();

        waitingPage = waiting.page();

        completedPage = completed.page();

        waitingHasNext = waiting.hasNext();

        completedHasNext = completed.hasNext();

        waitingTable.getItems().setAll(
            waiting.patients()
        );

        historyTable.getItems().setAll(
            completed.patients()
        );

        waitingPageLabel.setText(
            formatPage(waiting)
        );

        completedPageLabel.setText(
            formatPage(completed)
        );

        heapView.drawHeap(
            snapshot.heap()
        );

        historyView.refresh(completed);

        displayedNextPatient =
            snapshot.nextPatient();

        if (displayedNextPatient == null) {

            nextPatient.setText(
                "No waiting patients"
            );

            nextPatient.setStyle(
                "-fx-text-fill: #64748b;"
            );

        } else {

            Patient next = displayedNextPatient;

            nextPatient.setText(
                "#" + next.getId() + " | " +
                next.getName() + " | " +
                priorityName(
                    next.getPriority()
                )
            );

            String color = switch (
                next.getPriority()
            ) {

                case 1 -> "#dc2626";

                case 2 -> "#d97706";

                default -> "#059669";
            };

            nextPatient.setStyle(
                "-fx-text-fill: " + color + ";"
            );
        }

        serverOnline = true;

        lastRefreshTime =
            System.currentTimeMillis();

        updateConnectionLabel();
    }

    private String formatPage(
        ApiClient.PatientPage page
    ) {

        return "Page " +
            (page.page() + 1) +
            " / " +
            Math.max(1, page.totalPages()) +
            " | " +
            page.totalElements() +
            " records";
    }

    private void setBusy(boolean value) {

        busy = value;

        boolean disabled =
            value || !serverOnline;

        registerButton.setDisable(
            disabled
        );

        demoButton.setDisable(
            disabled
        );

        treatButton.setDisable(
            disabled
            || displayedNextPatient == null
        );

        refreshButton.setDisable(value);

        waitingPrevious.setDisable(
            disabled || waitingPage == 0
        );

        waitingNext.setDisable(
            disabled || !waitingHasNext
        );

        completedPrevious.setDisable(
            disabled || completedPage == 0
        );

        completedNext.setDisable(
            disabled || !completedHasNext
        );
    }

    private void refresh() {

        if (closing) {

            return;
        }

        if (busy) {

            refreshPending = true;

            return;
        }

        execute(null);
    }

    private void finishOperation() {

        setBusy(false);

        if (refreshPending && !closing) {

            refreshPending = false;

            refresh();
        }
    }

    private void execute(
        Function<ApiClient, String> operation
    ) {

        if (busy || closing) {

            return;
        }

        int requestedWaitingPage =
            waitingPage;

        int requestedCompletedPage =
            completedPage;

        setBusy(true);

        executor.submit(() -> {

            String message = null;

            boolean operationCompleted = false;

            try {

                if (operation != null) {

                    try {

                        message =
                            operation.apply(api);

                        operationCompleted = true;

                    } catch (
                        ApiClient.ConflictException ex
                    ) {

                        message =
                            "Treatment blocked: " +
                            "Patient queue changed. " +
                            "Review the new next patient.";
                    }
                }

                ApiClient.PagedHospitalSnapshot snapshot =
                    loadSnapshot(
                        requestedWaitingPage,
                        requestedCompletedPage
                    );

                String finalMessage = message;

                Platform.runLater(() -> {

                    if (closing) {

                        return;
                    }

                    try {

                        applySnapshot(snapshot);

                        if (finalMessage != null) {

                            status.setText(
                                finalMessage
                            );

                        } else if (
                            status.getText()
                                .startsWith("Connecting")
                            || status.getText()
                                .startsWith("Error")
                        ) {

                            status.setText(
                                "Connected to SmartER Server."
                            );
                        }

                    } finally {

                        finishOperation();
                    }
                });

            } catch (RuntimeException ex) {

                boolean completed =
                    operationCompleted;

                Platform.runLater(() -> {

                    if (closing) {

                        return;
                    }

                    serverOnline = false;

                    updateConnectionLabel();

                    if (completed) {

                        status.setText(
                            "Error refreshing data. " +
                            "Operation already completed."
                        );

                    } else {

                        status.setText(
                            "Error: " +
                            ex.getMessage() +
                            " | Check records before retrying."
                        );
                    }

                    finishOperation();
                });
            }
        });
    }

    @Override
    public void stop() {

        closing = true;

        if (refreshTimer != null) {

            refreshTimer.stop();
        }

        if (webSocket != null) {

            webSocket.close();
        }

        historyView.shutdown();

        executor.shutdownNow();
    }

    public static void main(String[] args) {

        launch(args);
    }
}
