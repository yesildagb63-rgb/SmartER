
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

    private final ApiClient api = new ApiClient();

    private Stage stage;
    private LoginView loginView;
    private Workspace workspace;

    private boolean closing = false;

    @Override
    public void start(Stage primaryStage) {

        stage = primaryStage;

        stage.setMinWidth(1000);
        stage.setMinHeight(700);

        showLogin();

        stage.show();
    }

    // ================= LOGIN =================

    private void showLogin() {

        if (closing) {
            return;
        }

        if (workspace != null) {
            workspace.shutdown();
            workspace = null;
        }

        if (loginView != null) {
            loginView.shutdown();
        }

        SessionManager.logout();

        loginView = new LoginView(user -> {

            if (closing) {
                SessionManager.logout();
                return;
            }

            loginView.shutdown();
            loginView = null;

            showDashboard();
        });

        stage.setTitle(
                "SmartER 3.1 - Staff Authentication"
        );

        stage.setScene(
                new Scene(loginView.createView(), 1100, 700)
        );
    }

    private void showDashboard() {

        if (!SessionManager.isLoggedIn()) {

            showLogin();

            return;
        }

        workspace = new Workspace();

        stage.setTitle(
                "SmartER 3.1 - Emergency Management System"
        );

        stage.setScene(workspace.createScene());

        workspace.start();
    }

    // ================= WORKSPACE =================

    private class Workspace {

        private final ExecutorService executor =
                Executors.newSingleThreadExecutor(r -> {

                    Thread thread = new Thread(
                            r, "SmartER-API-Worker"
                    );

                    thread.setDaemon(true);

                    return thread;
                });

        private final HeapView heapView = new HeapView();

        private final HistoryView historyView =
                new HistoryView();

        private AdminView adminView;
        private final AnalyticsView analyticsView =
                new AnalyticsView();

        private final Label totalLabel = new Label("0");
        private final Label waitingLabel = new Label("0");
        private final Label criticalLabel = new Label("0");
        private final Label completedLabel = new Label("0");

        private final Label connectionLabel =
                new Label("CONNECTING...");

        private final Label revisionLabel =
                new Label("Revision: 0");

        private final Label sessionLabel =
                new Label("30:00");

        private final Label nextPatientLabel =
                new Label("Loading patients...");

        private final Label statusLabel =
                new Label("Initializing secure workspace...");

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

        private final Button logoutButton =
                new Button("Sign Out");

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
        private Timeline sessionTimer;

        private boolean busy = false;
        private boolean refreshPending = false;
        private boolean serverOnline = false;
        private boolean closed = false;

        private long lastRefreshTime = 0;

        private int waitingPage = 0;
        private int completedPage = 0;

        private boolean waitingHasNext = false;
        private boolean completedHasNext = false;

        private Patient displayedNextPatient;

        // ================= SCENE =================

        private Scene createScene() {

            BorderPane root = new BorderPane();

            root.getStyleClass().add("root-panel");

            root.setStyle(
                    "-fx-background-color: #eef2f7;"
            );

            root.setTop(createHeader());

            HBox statistics = new HBox(
                    15,
                    createCard(
                            "Total Patients",
                            totalLabel,
                            "#2563eb"
                    ),
                    createCard(
                            "Waiting Patients",
                            waitingLabel,
                            "#0891b2"
                    ),
                    createCard(
                            "Critical Patients",
                            criticalLabel,
                            "#dc2626"
                    ),
                    createCard(
                            "Completed",
                            completedLabel,
                            "#059669"
                    )
            );

            VBox registration = createRegistrationForm();

            setupTable(waitingTable);
            setupTable(historyTable);

            setupPagination();

            VBox nextCard = createNextPatientCard();

            TabPane tabs = createTabs();

            VBox.setVgrow(tabs, Priority.ALWAYS);

            VBox rightPanel = new VBox(
                    15, nextCard, tabs
            );

            HBox.setHgrow(rightPanel, Priority.ALWAYS);

            HBox content = new HBox(
                    20, registration, rightPanel
            );

            VBox.setVgrow(content, Priority.ALWAYS);

            VBox center = new VBox(
                    20, statistics, content
            );

            center.setPadding(new Insets(20));

            root.setCenter(center);

            statusLabel.setPadding(
                    new Insets(10, 20, 10, 20)
            );

            statusLabel.setMaxWidth(Double.MAX_VALUE);

            statusLabel.setStyle(
                    "-fx-background-color: #101827;" +
                    "-fx-text-fill: #e2e8f0;"
            );

            root.setBottom(statusLabel);

            Scene scene = new Scene(root, 1450, 850);

            var stylesheet = getClass()
                    .getResource("/style.css");

            if (stylesheet != null) {

                scene.getStylesheets().add(
                        stylesheet.toExternalForm()
                );
            }

            setBusy(false);

            return scene;
        }

        // ================= HEADER =================

        private HBox createHeader() {

            Label brand = new Label("SmartER 3.1");

            brand.setStyle(
                    "-fx-font-size: 30px;" +
                    "-fx-font-weight: bold;" +
                    "-fx-text-fill: #2dd4bf;"
            );

            Label subtitle = new Label(
                    "Emergency Management System"
            );

            subtitle.setStyle(
                    "-fx-text-fill: #94a3b8;"
            );

            VBox branding = new VBox(
                    4, brand, subtitle
            );

            Region spacer = new Region();

            HBox.setHgrow(spacer, Priority.ALWAYS);

            Label username = new Label(
                    SessionManager.getFullName()
            );

            username.setStyle(
                    "-fx-text-fill: white;" +
                    "-fx-font-weight: bold;"
            );

            Label roleLabel = new Label(
                    SessionManager.getRole()
            );

            roleLabel.setStyle(
                    "-fx-text-fill: #38bdf8;" +
                    "-fx-font-weight: bold;"
            );

            sessionLabel.setStyle(
                    "-fx-text-fill: #4ade80;" +
                    "-fx-font-weight: bold;"
            );

            HBox userDetails = new HBox(
                    12, roleLabel, sessionLabel
            );

            VBox account = new VBox(
                    5, username, userDetails
            );

            revisionLabel.setStyle(
                    "-fx-text-fill: #94a3b8;"
            );

            connectionLabel.setStyle(
                    "-fx-text-fill: #f59e0b;" +
                    "-fx-font-weight: bold;"
            );

            refreshButton.setOnAction(e -> refresh());

            styleButton(refreshButton, "#0891b2");

            logoutButton.setOnAction(e -> {

                if (busy) {
                    return;
                }

                showLogin();
            });

            styleButton(logoutButton, "#dc2626");

            HBox header = new HBox(
                    20,
                    branding,
                    spacer,
                    revisionLabel,
                    connectionLabel,
                    account,
                    refreshButton,
                    logoutButton
            );

            header.setAlignment(Pos.CENTER_LEFT);

            header.setPadding(new Insets(20));

            header.setStyle(
                    "-fx-background-color: #101827;"
            );

            return header;
        }

        // ================= STATISTICS =================

        private VBox createCard(
                String title,
                Label value,
                String color
        ) {

            Label heading = new Label(title);

            heading.setStyle(
                    "-fx-text-fill: #64748b;" +
                    "-fx-font-size: 13px;"
            );

            value.setStyle(
                    "-fx-font-size: 32px;" +
                    "-fx-font-weight: bold;" +
                    "-fx-text-fill: " + color + ";"
            );

            VBox card = new VBox(
                    10, heading, value
            );

            card.getStyleClass().add("card");

            card.setPadding(new Insets(20));

            card.setMaxWidth(Double.MAX_VALUE);

            card.setStyle(
                    "-fx-background-color: white;" +
                    "-fx-background-radius: 12;"
            );

            HBox.setHgrow(card, Priority.ALWAYS);

            return card;
        }

        // ================= REGISTRATION =================

        private VBox createRegistrationForm() {

            Label title = new Label("Register Patient");

            title.setStyle(
                    "-fx-font-size: 19px;" +
                    "-fx-font-weight: bold;"
            );

            TextField nameField = new TextField();

            nameField.setPromptText("Patient Name");

            TextField ageField = new TextField();

            ageField.setPromptText("Age");

            ComboBox<String> priority =
                    new ComboBox<>();

            priority.getItems().addAll(
                    "1 - Critical",
                    "2 - Urgent",
                    "3 - Normal"
            );

            priority.getSelectionModel().select(2);

            priority.setMaxWidth(Double.MAX_VALUE);

            registerButton.setMaxWidth(Double.MAX_VALUE);
            demoButton.setMaxWidth(Double.MAX_VALUE);

            styleButton(registerButton, "#0891b2");
            styleButton(demoButton, "#0891b2");

            registerButton.setOnAction(e -> {

                String name = nameField.getText().trim();

                int age;

                try {

                    age = Integer.parseInt(
                            ageField.getText().trim()
                    );

                } catch (NumberFormatException ex) {

                    statusLabel.setText(
                            "Enter a valid patient age."
                    );

                    return;
                }

                if (name.isBlank()
                        || name.length() > 150
                        || age < 0
                        || age > 120) {

                    statusLabel.setText(
                            "Invalid patient information."
                    );

                    return;
                }

                int selectedPriority =
                        priority.getSelectionModel()
                                .getSelectedIndex() + 1;

                execute(client -> {

                    Patient patient =
                            client.registerPatient(
                                    name,
                                    age,
                                    selectedPriority
                            );

                    Platform.runLater(() -> {

                        if (!closed) {

                            nameField.clear();
                            ageField.clear();

                            priority.getSelectionModel()
                                    .select(2);
                        }
                    });

                    return "Registered patient #" +
                            patient.getId();
                });
            });

            demoButton.setOnAction(e -> execute(client -> {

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
            }));

            Label information = new Label(
                    "PRIORITY RULES\n\n" +
                    "1 - Critical\n" +
                    "2 - Urgent\n" +
                    "3 - Normal\n\n" +
                    "Min Heap Priority Queue\n" +
                    "Hash Table Patient Search\n" +
                    "Linked List History\n\n" +
                    "Educational simulation only."
            );

            information.setWrapText(true);

            information.setStyle(
                    "-fx-text-fill: #64748b;"
            );

            VBox form = new VBox(
                    13,
                    title,
                    new Label("Patient Name"),
                    nameField,
                    new Label("Age"),
                    ageField,
                    new Label("Priority"),
                    priority,
                    registerButton,
                    new Separator(),
                    demoButton,
                    new Separator(),
                    information
            );

            form.setPadding(new Insets(20));
            form.setPrefWidth(280);
            form.setMinWidth(260);

            form.setStyle(
                    "-fx-background-color: white;" +
                    "-fx-background-radius: 12;"
            );

            if (!SessionManager.canRegisterPatient()) {

                nameField.setDisable(true);
                ageField.setDisable(true);
                priority.setDisable(true);

                registerButton.setVisible(false);
                registerButton.setManaged(false);

                demoButton.setVisible(false);
                demoButton.setManaged(false);

                title.setText("Read-Only Access");
            }

            return form;
        }

        // ================= NEXT PATIENT =================

        private VBox createNextPatientCard() {

            Label title = new Label("NEXT PATIENT");

            title.setStyle(
                    "-fx-font-size: 18px;" +
                    "-fx-font-weight: bold;"
            );

            nextPatientLabel.setStyle(
                    "-fx-font-size: 22px;" +
                    "-fx-font-weight: bold;"
            );

            treatButton.setMaxWidth(Double.MAX_VALUE);

            styleButton(treatButton, "#059669");

            treatButton.setOnAction(e -> {

                if (displayedNextPatient == null) {
                    return;
                }

                int expectedId =
                        displayedNextPatient.getId();

                execute(client -> {

                    Patient patient =
                            client.treatNextPatient(
                                    expectedId
                            );

                    return patient == null
                            ? "No waiting patients."
                            : "Completed patient #" +
                              patient.getId() +
                              " - " + patient.getName();
                });
            });

            if (!SessionManager.canTreatPatient()) {

                treatButton.setVisible(false);
                treatButton.setManaged(false);
            }

            VBox card = new VBox(
                    12, title,
                    nextPatientLabel,
                    treatButton
            );

            card.setPadding(new Insets(20));

            card.setStyle(
                    "-fx-background-color: white;" +
                    "-fx-background-radius: 12;"
            );

            return card;
        }

        // ================= TABS =================

        private TabPane createTabs() {

            TabPane tabs = new TabPane();

            tabs.setTabClosingPolicy(
                    TabPane.TabClosingPolicy.UNAVAILABLE
            );

            tabs.getTabs().addAll(

                    new Tab(
                            "Waiting Patients",
                            createTablePanel(
                                    waitingTable,
                                    waitingPrevious,
                                    waitingNext,
                                    waitingPageLabel
                            )
                    ),

                    new Tab(
                            "Patient History",
                            createTablePanel(
                                    historyTable,
                                    completedPrevious,
                                    completedNext,
                                    completedPageLabel
                            )
                    )
            );

            ScrollPane historyScroll =
                    new ScrollPane(historyView);

            historyScroll.setFitToWidth(true);

            tabs.getTabs().add(
                    new Tab("Linked List", historyScroll)
            );

            if (SessionManager.isAdmin()) {

                ScrollPane heapScroll =
                        new ScrollPane(heapView);

                ScrollPane analyticsScroll =
                        new ScrollPane(analyticsView);

                analyticsScroll.setFitToWidth(true);

                tabs.getTabs().addAll(

                        new Tab(
                                "Live Min Heap",
                                heapScroll
                        ),

                        new Tab(
                                "Analytics",
                                analyticsScroll
                        )
                );
            }

            if (SessionManager.isAdmin()) {
                Tab adminTab = new Tab("Admin Center");
                adminTab.setOnSelectionChanged(e -> { if (adminTab.isSelected() && adminView == null) { adminView = new AdminView(); adminTab.setContent(adminView); } });
                tabs.getTabs().add(adminTab);
            }
            return tabs;
        }

        // ================= TABLES =================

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
                                    data.getValue()
                                            .getPriority()
                            )
                    )
            );

            priorityColumn.setCellFactory(column ->
                    new TableCell<>() {

                        @Override
                        protected void updateItem(
                                String item,
                                boolean empty
                        ) {

                            super.updateItem(item, empty);

                            setText(
                                    empty ? null : item
                            );

                            setStyle("");

                            if (!empty && item != null) {

                                String color =
                                        switch (item) {

                                            case "Critical" ->
                                                    "#dc2626";

                                            case "Urgent" ->
                                                    "#d97706";

                                            default ->
                                                    "#059669";
                                        };

                                setStyle(
                                        "-fx-font-weight: bold;" +
                                        "-fx-text-fill: " +
                                        color + ";"
                                );
                            }
                        }
                    }
            );

            table.getColumns().setAll(
                    idColumn,
                    nameColumn,
                    ageColumn,
                    priorityColumn
            );

            for (var column : table.getColumns()) {
                column.setSortable(false);
            }

            table.setColumnResizePolicy(
                    TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
            );

            table.setPlaceholder(
                    new Label("No patient records.")
            );
        }

        private VBox createTablePanel(
                TableView<Patient> table,
                Button previous,
                Button next,
                Label pageLabel
        ) {

            Region left = new Region();
            Region right = new Region();

            HBox.setHgrow(left, Priority.ALWAYS);
            HBox.setHgrow(right, Priority.ALWAYS);

            styleButton(previous, "#0891b2");
            styleButton(next, "#0891b2");

            HBox navigation = new HBox(
                    10,
                    previous,
                    left,
                    pageLabel,
                    right,
                    next
            );

            navigation.setAlignment(Pos.CENTER);

            navigation.setPadding(new Insets(10));

            VBox panel = new VBox(
                    10, table, navigation
            );

            VBox.setVgrow(table, Priority.ALWAYS);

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

        // ================= START SERVICES =================

        private void start() {

            startWebSocket();

            startFallbackTimer();

            startSessionTimer();

            refresh();
        }

        private void startWebSocket() {

            webSocket = new WebSocketClient(

                    () -> Platform.runLater(() -> {

                        if (!closed) {
                            refresh();
                        }
                    }),

                    status -> Platform.runLater(() -> {

                        if (!closed) {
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

                                if (closed || busy) {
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

        // ================= SESSION TIMER =================

        private void startSessionTimer() {

            sessionTimer = new Timeline(

                    new KeyFrame(
                            Duration.seconds(1),
                            e -> updateSession()
                    )
            );

            sessionTimer.setCycleCount(
                    Timeline.INDEFINITE
            );

            sessionTimer.play();

            updateSession();
        }

        private void updateSession() {

            if (closed) {
                return;
            }

            if (!SessionManager.isLoggedIn()) {

                showLogin();

                return;
            }

            long seconds =
                    SessionManager.getRemainingSeconds();

            sessionLabel.setText(

                    String.format(
                            "%02d:%02d",
                            seconds / 60,
                            seconds % 60
                    )
            );

            sessionLabel.setStyle(
                    "-fx-font-weight: bold;" +
                    "-fx-text-fill: " +
                    (seconds < 120
                            ? "#f87171;"
                            : "#4ade80;")
            );
        }

        // ================= CONNECTION STATUS =================

        private void updateConnectionLabel() {

            boolean live =
                    webSocket != null
                    && webSocket.isConnected();

            String text;
            String color;

            if (serverOnline && live) {

                text = "LIVE CONNECTION";
                color = "#4ade80";

            } else if (serverOnline) {

                text = "HTTP FALLBACK";
                color = "#f59e0b";

            } else if (live) {

                text = "SYNCHRONIZING...";
                color = "#f59e0b";

            } else {

                text = "RECONNECTING...";
                color = "#f87171";
            }

            connectionLabel.setText(text);

            connectionLabel.setStyle(
                    "-fx-font-weight: bold;" +
                    "-fx-text-fill: " + color + ";"
            );
        }

        // ================= SNAPSHOT =================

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

            int safeWaitingPage = Math.min(
                    requestedWaitingPage,
                    Math.max(
                            0,
                            snapshot.waiting()
                                    .totalPages() - 1
                    )
            );

            int safeCompletedPage = Math.min(
                    requestedCompletedPage,
                    Math.max(
                            0,
                            snapshot.completed()
                                    .totalPages() - 1
                    )
            );

            if (safeWaitingPage != requestedWaitingPage
                    || safeCompletedPage
                    != requestedCompletedPage) {

                snapshot = api.getPagedSnapshot(
                        safeWaitingPage,
                        safeCompletedPage,
                        PAGE_SIZE
                );
            }

            return snapshot;
        }

        private void applySnapshot(
                ApiClient.PagedHospitalSnapshot snapshot
        ) {

            ApiClient.Statistics statistics =
                    snapshot.statistics();

            totalLabel.setText(
                    String.valueOf(statistics.total())
            );

            waitingLabel.setText(
                    String.valueOf(statistics.waiting())
            );

            criticalLabel.setText(
                    String.valueOf(statistics.critical())
            );

            completedLabel.setText(
                    String.valueOf(statistics.completed())
            );

            revisionLabel.setText(
                    "Revision: " + snapshot.revision()
            );

            waitingPage = snapshot.waiting().page();

            completedPage = snapshot.completed().page();

            waitingHasNext =
                    snapshot.waiting().hasNext();

            completedHasNext =
                    snapshot.completed().hasNext();

            waitingTable.getItems().setAll(
                    snapshot.waiting().patients()
            );

            historyTable.getItems().setAll(
                    snapshot.completed().patients()
            );

            waitingPageLabel.setText(
                    formatPage(snapshot.waiting())
            );

            completedPageLabel.setText(
                    formatPage(snapshot.completed())
            );

            if (SessionManager.isAdmin()) {

                heapView.drawHeap(snapshot.heap());
            }

            historyView.refresh(snapshot.completed());

            displayedNextPatient =
                    snapshot.nextPatient();

            if (displayedNextPatient == null) {

                nextPatientLabel.setText(
                        "No waiting patients"
                );

                nextPatientLabel.setStyle(
                        "-fx-font-size: 22px;" +
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: #334155;"
                );

            } else {

                nextPatientLabel.setText(
                        "#" + displayedNextPatient.getId()
                        + " - "
                        + displayedNextPatient.getName()
                        + " | "
                        + priorityName(
                                displayedNextPatient
                                        .getPriority()
                        )
                );

                String color = switch (
                        displayedNextPatient.getPriority()
                ) {

                    case 1 -> "#dc2626";
                    case 2 -> "#d97706";
                    default -> "#059669";
                };

                nextPatientLabel.setStyle(
                        "-fx-font-size: 22px;" +
                        "-fx-font-weight: bold;" +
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

            return "Page " + (page.page() + 1)
                    + " / "
                    + Math.max(1, page.totalPages())
                    + " | "
                    + page.totalElements()
                    + " records";
        }

        // ================= BACKGROUND OPERATIONS =================

        private void refresh() {

            if (closed) {
                return;
            }

            if (!SessionManager.isLoggedIn()) {

                showLogin();

                return;
            }

            if (busy) {

                refreshPending = true;

                return;
            }

            execute(null);
        }

        private void execute(
                Function<ApiClient, String> operation
        ) {

            if (closed || busy) {
                return;
            }

            if (!SessionManager.isLoggedIn()) {

                showLogin();

                return;
            }

            int requestedWaitingPage = waitingPage;

            int requestedCompletedPage = completedPage;

            setBusy(true);

            executor.submit(() -> {

                String message = "System synchronized.";

                boolean operationCompleted = false;

                try {

                    if (operation != null) {

                        try {

                            message = operation.apply(api);

                            operationCompleted = true;

                        } catch (
                                ApiClient.ConflictException e
                        ) {

                            message =
                                    "Queue changed. " +
                                    "Review the next patient.";
                        }
                    }

                    ApiClient.PagedHospitalSnapshot snapshot =
                            loadSnapshot(
                                    requestedWaitingPage,
                                    requestedCompletedPage
                            );

                    String finalMessage = message;

                    Platform.runLater(() -> {

                        if (closed) {
                            return;
                        }

                        try {

                            applySnapshot(snapshot);

                            statusLabel.setText(
                                    finalMessage
                            );

                        } finally {

                            finishOperation();
                        }
                    });

                } catch (
                        ApiClient.AuthenticationException e
                ) {

                    Platform.runLater(() -> {

                        if (!closed) {
                            showLogin();
                        }
                    });

                } catch (
                        ApiClient.AuthorizationException e
                ) {

                    Platform.runLater(() -> {

                        if (!closed) {

                            statusLabel.setText(
                                    "Access denied: "
                                    + e.getMessage()
                            );

                            finishOperation();
                        }
                    });

                } catch (RuntimeException e) {

                    boolean completed = operationCompleted;

                    Platform.runLater(() -> {

                        if (closed) {
                            return;
                        }

                        serverOnline = false;

                        updateConnectionLabel();

                        statusLabel.setText(

                                completed
                                ? "Operation completed, " +
                                  "but refresh failed."
                                : "Request failed. " +
                                  "Check the queue before retrying."
                        );

                        finishOperation();
                    });
                }
            });
        }

        private void finishOperation() {

            setBusy(false);

            if (refreshPending && !closed) {

                refreshPending = false;

                refresh();
            }
        }

        private void setBusy(boolean value) {

            busy = value;

            boolean unavailable =
                    busy || !serverOnline;

            registerButton.setDisable(
                    unavailable
                    || !SessionManager.canRegisterPatient()
            );

            demoButton.setDisable(
                    unavailable
                    || !SessionManager.canRegisterPatient()
            );

            treatButton.setDisable(
                    unavailable
                    || displayedNextPatient == null
                    || !SessionManager.canTreatPatient()
            );

            waitingPrevious.setDisable(
                    unavailable || waitingPage <= 0
            );

            waitingNext.setDisable(
                    unavailable || !waitingHasNext
            );

            completedPrevious.setDisable(
                    unavailable || completedPage <= 0
            );

            completedNext.setDisable(
                    unavailable || !completedHasNext
            );

            refreshButton.setDisable(busy);

            logoutButton.setDisable(busy);
        }

        // ================= UTILITIES =================

        private String priorityName(int priority) {

            return switch (priority) {

                case 1 -> "Critical";
                case 2 -> "Urgent";
                default -> "Normal";
            };
        }

        private void styleButton(
                Button button,
                String color
        ) {

            button.setPrefHeight(40);

            button.setStyle(
                    "-fx-background-color: " + color + ";" +
                    "-fx-text-fill: white;" +
                    "-fx-font-weight: bold;" +
                    "-fx-background-radius: 8;" +
                    "-fx-cursor: hand;" +
                    "-fx-padding: 10 16 10 16;"
            );
        }

        // ================= SHUTDOWN =================

        private void shutdown() {

            if (closed) {
                return;
            }

            closed = true;

            if (refreshTimer != null) {
                refreshTimer.stop();
            }

            if (sessionTimer != null) {
                sessionTimer.stop();
            }

            if (webSocket != null) {
                webSocket.close();
            }

            if (adminView != null) adminView.close();
            historyView.shutdown();

            executor.shutdownNow();

            waitingTable.getItems().clear();
            historyTable.getItems().clear();

            displayedNextPatient = null;
        }
    }

    // ================= APPLICATION SHUTDOWN =================

    @Override
    public void stop() {

        closing = true;

        if (workspace != null) {
            workspace.shutdown();
        }

        if (loginView != null) {
            loginView.shutdown();
        }

        SessionManager.logout();
    }

    public static void main(String[] args) {

        launch(args);
    }
}
