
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
                UiLanguage.text("SmartER 4.1.0 - Personel Girişi", "SmartER 4.1.0 - Staff Authentication")
        );

        stage.setScene(
                new Scene(loginRoot(), 1100, 700)
        );
    }

    private javafx.scene.Parent loginRoot() {
        BorderPane root = (BorderPane) loginView.createView();
        HBox header = (HBox) root.getTop();
        ToggleGroup languages = new ToggleGroup();
        ToggleButton tr = new ToggleButton("Türkçe"), en = new ToggleButton("English");
        for (ToggleButton b : java.util.List.of(tr,en)) { b.setToggleGroup(languages); b.setStyle("-fx-background-color: #334155; -fx-text-fill: white; -fx-padding: 10 16;"); }
        ToggleButton active = UiLanguage.isTurkish() ? tr : en;
        active.setSelected(true); active.setStyle("-fx-background-color: #0891b2; -fx-text-fill: white; -fx-padding: 10 16;");
        tr.setOnAction(e -> { if (!UiLanguage.isTurkish()) { UiLanguage.setTurkish(true); showLogin(); } else tr.setSelected(true); });
        en.setOnAction(e -> { if (UiLanguage.isTurkish()) { UiLanguage.setTurkish(false); showLogin(); } else en.setSelected(true); });
        header.getChildren().add(new HBox(4,tr,en));
        return root;
    }

    private Button languageButton(boolean signedIn) {
        Button button = new Button(UiLanguage.isTurkish() ? "EN" : "TR");
        button.setStyle("-fx-background-color: #334155; -fx-text-fill: white; -fx-font-weight: bold;");
        button.setTooltip(new Tooltip(UiLanguage.text("İngilizceye geç", "Switch to Turkish")));
        button.setOnAction(e -> {
            if (signedIn) {
                Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    UiLanguage.text("Dil değişikliği için yeniden giriş yapmanız gerekir. Devam edilsin mi?", "Changing language requires signing in again. Continue?"), ButtonType.OK, ButtonType.CANCEL);
                if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
            }
            UiLanguage.toggle();
            showLogin();
        });
        return button;
    }

    private void showDashboard() {

        if (!SessionManager.isLoggedIn()) {

            showLogin();

            return;
        }

        workspace = new Workspace();

        stage.setTitle(
                UiLanguage.text("SmartER 4.1.0 - Acil Servis Yönetim Sistemi", "SmartER 4.1.0 - Emergency Management System")
        );

        stage.setScene(workspace.createScene());

        workspace.start();
    }

    // ================= WORKSPACE =================

    private class Workspace {
        private SmartTransferView smartTransferView;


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
                new Label(UiLanguage.text("BAĞLANIYOR...", "CONNECTING..."));

        private final Label revisionLabel =
                new Label("Revision: 0");

        private final Label sessionLabel =
                new Label("30:00");

        private final Label nextPatientLabel =
                new Label(UiLanguage.text("Hastalar yükleniyor...", "Loading patients..."));

        private final Label statusLabel =
                new Label(UiLanguage.text("Güvenli çalışma alanı hazırlanıyor...", "Initializing secure workspace..."));

        private final Label waitingPageLabel =
                new Label(UiLanguage.text("Sayfa 1", "Page 1"));

        private final Label completedPageLabel =
                new Label(UiLanguage.text("Sayfa 1", "Page 1"));

        private final TableView<Patient> waitingTable =
                new TableView<>();

        private final TableView<Patient> historyTable =
                new TableView<>();

        private final Button registerButton =
                new Button(UiLanguage.text("Hasta Kaydet", "Register Patient"));

        private final Button treatButton =
                new Button(UiLanguage.text("Sıradaki Hastayı Tedavi Et", "Treat Next Patient"));

        private final Button demoButton =
                new Button(UiLanguage.text("Örnek Hastaları Yükle", "Load Demo Patients"));

        private final Button refreshButton =
                new Button(UiLanguage.text("Yenile", "Refresh"));

        private final Button logoutButton =
                new Button(UiLanguage.text("Çıkış Yap", "Sign Out"));

        private final Button waitingPrevious =
                new Button(UiLanguage.text("Önceki", "Previous"));

        private final Button waitingNext =
                new Button(UiLanguage.text("Sonraki", "Next"));

        private final Button completedPrevious =
                new Button(UiLanguage.text("Önceki", "Previous"));

        private final Button completedNext =
                new Button(UiLanguage.text("Sonraki", "Next"));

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
        private final WorkspaceExtras extras = new WorkspaceExtras(() -> waitingTable.refresh());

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
                            UiLanguage.text("Toplam Hasta", "Total Patients"),
                            totalLabel,
                            "#2563eb"
                    ),
                    createCard(
                            UiLanguage.text("Bekleyen Hastalar", "Waiting Patients"),
                            waitingLabel,
                            "#0891b2"
                    ),
                    createCard(
                            UiLanguage.text("Kritik Hastalar", "Critical Patients"),
                            criticalLabel,
                            "#dc2626"
                    ),
                    createCard(
                            UiLanguage.text("Tamamlanan", "Completed"),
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

            tabs.getStyleClass().add("workspace-tabs");
            VBox.setVgrow(tabs, Priority.ALWAYS);

            ScrollPane registrationScroll = new ScrollPane(registration);
            registrationScroll.setFitToWidth(true);
            registrationScroll.setPrefWidth(290);
            registrationScroll.setMinWidth(270);
            registrationScroll.getStyleClass().add("registration-scroll");
            VBox rightPanel = new VBox(12, nextCard, tabs);
            HBox.setHgrow(rightPanel, Priority.ALWAYS);
            HBox content = new HBox(12, registrationScroll, rightPanel);
            VBox.setVgrow(content, Priority.ALWAYS);
            // Keep patient controls on patient screens; give other modules full width.
            tabs.getSelectionModel().selectedIndexProperty().addListener((obs, old, index) -> {
                boolean patientScreen = index.intValue() == 1 || index.intValue() == 2;
                registrationScroll.setVisible(patientScreen);
                registrationScroll.setManaged(patientScreen);
                nextCard.setVisible(patientScreen);
                nextCard.setManaged(patientScreen);
            });
            registrationScroll.setVisible(false); registrationScroll.setManaged(false);
            nextCard.setVisible(false); nextCard.setManaged(false);
            VBox center = new VBox(12, statistics, content);
            center.setPadding(new Insets(14));
            root.setCenter(center);
            root.setLeft(createNavigation(tabs));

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

            WorkspaceExtras.applyTheme(scene);
            setBusy(false);

            return scene;
        }

        // ================= HEADER =================

        private HBox createHeader() {

            Label brand = new Label(UiLanguage.text("SmartER 4.1.0", "SmartER 4.1.0"));

            brand.setStyle(
                    "-fx-font-size: 30px;" +
                    "-fx-font-weight: bold;" +
                    "-fx-text-fill: #2dd4bf;"
            );

            Label subtitle = new Label(
                    UiLanguage.text("Acil Servis Yönetim Sistemi", "Emergency Management System")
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
                    languageButton(true),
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

            card.getStyleClass().add("extra-surface");

            HBox.setHgrow(card, Priority.ALWAYS);

            return card;
        }

        // ================= REGISTRATION =================

        private VBox createRegistrationForm() {

            Label title = new Label(UiLanguage.text("Hasta Kaydet", "Register Patient"));

            title.setStyle(
                    "-fx-font-size: 19px;" +
                    "-fx-font-weight: bold;"
            );

            TextField nameField = new TextField();

            nameField.setPromptText(UiLanguage.text("Hasta Adı", "Patient Name"));

            TextField ageField = new TextField();

            ageField.setPromptText(UiLanguage.text("Yaş", "Age"));

            ComboBox<String> priority =
                    new ComboBox<>();

            priority.getItems().addAll(
                    UiLanguage.text("1 - Kritik", "1 - Critical"),
                    UiLanguage.text("2 - Acil", "2 - Urgent"),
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

                    UiFeedback.show(registerButton, false, UiLanguage.text("Geçerli bir yaş girin.", "Enter a valid patient age."));

                    return;
                }

                if (name.isBlank()
                        || name.length() > 150
                        || age < 0
                        || age > 120) {

                    UiFeedback.show(registerButton, false, UiLanguage.text("Hasta adı ve 0–120 arası yaş girin.", "Enter a patient name and age between 0 and 120."));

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

                    return UiLanguage.text("Hasta kaydedildi #", "Registered patient #") +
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

                return UiLanguage.text("Dört örnek hasta kaydedildi.", "Four demo patients registered.");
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
                    new Label(UiLanguage.text("Hasta Adı", "Patient Name")),
                    nameField,
                    new Label(UiLanguage.text("Yaş", "Age")),
                    ageField,
                    new Label(UiLanguage.text("Öncelik", "Priority")),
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

            form.getStyleClass().add("extra-surface");

            if (!SessionManager.canRegisterPatient()) {

                nameField.setDisable(true);
                ageField.setDisable(true);
                priority.setDisable(true);

                registerButton.setVisible(false);
                registerButton.setManaged(false);

                demoButton.setVisible(false);
                demoButton.setManaged(false);

                title.setText(UiLanguage.text("Salt Okunur Erişim", "Read-Only Access"));
            }

            return form;
        }

        // ================= NEXT PATIENT =================

        private VBox createNextPatientCard() {

            Label title = new Label(UiLanguage.text("SIRADAKİ HASTA", "NEXT PATIENT"));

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
                            ? UiLanguage.text("Bekleyen hasta yok.", "No waiting patients.")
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

            card.getStyleClass().add("extra-surface");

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
                            UiLanguage.text("Bekleyen Hastalar", "Waiting Patients"),
                            createTablePanel(
                                    waitingTable,
                                    waitingPrevious,
                                    waitingNext,
                                    waitingPageLabel
                            )
                    ),

                    new Tab(
                            UiLanguage.text("Hasta Geçmişi", "Patient History"),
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
                    new Tab(UiLanguage.text("Bağlı Liste", "Linked List"), historyScroll)
            );

            if (SessionManager.isAdmin()) {

                ScrollPane heapScroll =
                        new ScrollPane(heapView);

                ScrollPane analyticsScroll =
                        new ScrollPane(analyticsView);

                analyticsScroll.setFitToWidth(true);

                tabs.getTabs().addAll(

                        new Tab(
                                UiLanguage.text("Canlı Min Heap", "Live Min Heap"),
                                heapScroll
                        ),

                        new Tab(
                                UiLanguage.text("Analizler", "Analytics"),
                                analyticsScroll
                        )
                );
            }

            if (SessionManager.isAdmin()) {
                Tab adminTab = new Tab(UiLanguage.text("Yönetim Merkezi", "Admin Center"));
                adminTab.setOnSelectionChanged(e -> { if (adminTab.isSelected() && adminView == null) { adminView = new AdminView(); ScrollPane adminScroll = new ScrollPane(adminView); adminScroll.setFitToWidth(true); adminTab.setContent(adminScroll); } });
                tabs.getTabs().add(adminTab);
                CapacityCenter capacityCenter = new CapacityCenter();
                ScrollPane capacityScroll = new ScrollPane(capacityCenter); capacityScroll.setFitToWidth(true);
                tabs.getTabs().add(new Tab(UiLanguage.text("Kapasite Merkezi", "Capacity Center"), capacityScroll));
                ScrollPane simulationScroll = new ScrollPane(new DisasterView(capacityCenter));
                simulationScroll.setFitToWidth(true);
                tabs.getTabs().add(new Tab(UiLanguage.text("Afet Merkezi", "Disaster Center"), simulationScroll));
                smartTransferView = new SmartTransferView(capacityCenter);
                smartTransferView.onNotification(extras::notifyEvent);
                ScrollPane transferScroll = new ScrollPane(smartTransferView);
                transferScroll.setFitToWidth(true);
                transferScroll.setFitToHeight(false);
                transferScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.ALWAYS);
                transferScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
                transferScroll.setPannable(false);
                tabs.getTabs().add(new Tab(UiLanguage.text("Akıllı Sevk", "Smart Transfer"), transferScroll));
 tabs.getTabs().add(new Tab(UiLanguage.text("Sevk Geçmişi", "Transfer History"),new TransferHistoryView()));
            }
            tabs.getTabs().add(0, new Tab(UiLanguage.text("Genel Bakış", "Overview"), createOverview(tabs)));
            tabs.getTabs().addAll(new Tab(UiLanguage.text("Canlı Hasta Çağrı", "Live Patient Call"), extras.calls()), new Tab(UiLanguage.text("Bildirim Merkezi", "Notifications"), extras.notifications()), new Tab(UiLanguage.text("Ayarlar", "Settings"), extras.settings(() -> languageButton(true).fire(), () -> WorkspaceExtras.applyTheme(stage.getScene()))));
            tabs.getSelectionModel().select(0);
            return tabs;
        }

        private ScrollPane createOverview(TabPane tabs) {
            VBox panel = new VBox(20);
            panel.setPadding(new Insets(24));
            Label heading = new Label(UiLanguage.text("Genel Bakış", "Overview"));
            heading.setStyle("-fx-font-size: 28px; -fx-font-weight: bold;");
            Label sub = new Label(UiLanguage.text("Acil servis operasyon merkezi", "Emergency operations center"));
            javafx.scene.chart.PieChart.Data completed = new javafx.scene.chart.PieChart.Data(UiLanguage.text("Tamamlanan", "Completed"), 0);
            javafx.scene.chart.PieChart.Data waiting = new javafx.scene.chart.PieChart.Data(UiLanguage.text("Bekleyen", "Waiting"), 0);
            Runnable update = () -> {
                try { completed.setPieValue(Double.parseDouble(completedLabel.getText())); waiting.setPieValue(Double.parseDouble(waitingLabel.getText())); } catch (NumberFormatException ignored) { }
            };
            completedLabel.textProperty().addListener((o,a,b) -> update.run());
            waitingLabel.textProperty().addListener((o,a,b) -> update.run());
            javafx.scene.chart.PieChart chart = new javafx.scene.chart.PieChart(javafx.collections.FXCollections.observableArrayList(completed, waiting));
            chart.setTitle(UiLanguage.text("Hasta durum dağılımı", "Patient status distribution"));
            chart.setAnimated(false); chart.setPrefHeight(310);
            chart.getStyleClass().add("extra-surface");
            completed.nodeProperty().addListener((o,a,b) -> { if(b != null) b.setStyle("-fx-pie-color: #059669;"); });
            waiting.nodeProperty().addListener((o,a,b) -> { if(b != null) b.setStyle("-fx-pie-color: #0891b2;"); });
            if(completed.getNode()!=null) completed.getNode().setStyle("-fx-pie-color: #059669;");
            if(waiting.getNode()!=null) waiting.getNode().setStyle("-fx-pie-color: #0891b2;");
            Label live = new Label(); live.textProperty().bind(connectionLabel.textProperty());
            live.setStyle("-fx-font-size: 16px;");
            Label quick = new Label(UiLanguage.text("Hızlı işlemler", "Quick actions"));
            quick.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
            FlowPane actions = new FlowPane(12,12);
            String[] names = {UiLanguage.text("Hasta işlemleri", "Patient care"), UiLanguage.text("Hasta Geçmişi", "Patient History"), UiLanguage.text("Akıllı Sevk", "Smart Transfer"), UiLanguage.text("Afet Merkezi", "Disaster Center")};
            String[] targets = {UiLanguage.text("Bekleyen Hastalar", "Waiting Patients"), names[1], names[2], names[3]};
            for(int i=0;i<names.length;i++) {
                final String target=targets[i];
                Tab tab=tabs.getTabs().stream().filter(t -> target.equals(t.getText())).findFirst().orElse(null);
                if(tab==null) continue;
                Button button=new Button(names[i]); styleButton(button,"#0e7490");
                button.setOnAction(e -> tabs.getSelectionModel().select(tab)); actions.getChildren().add(button);
            }
            panel.getChildren().addAll(heading,sub,live,chart,quick,actions);
            ScrollPane scroll=new ScrollPane(panel); scroll.setFitToWidth(true); return scroll;
        }

        private VBox createNavigation(TabPane tabs) {
            VBox menu = new VBox(5);
            menu.getStyleClass().add("workspace-menu");
            ToggleGroup group = new ToggleGroup();
            java.util.List<ToggleButton> buttons = new java.util.ArrayList<>();
            java.util.List<Label> headings = new java.util.ArrayList<>();
            
            Button collapse = new Button("☰");
            collapse.getStyleClass().add("nav-collapse");
            collapse.setMaxWidth(Double.MAX_VALUE);
            collapse.setAccessibleText(UiLanguage.text("Menüyü aç veya kapat", "Toggle navigation"));
            menu.getChildren().add(collapse);
            for (int i = 0; i < tabs.getTabs().size(); i++) {
                String heading = i == tabs.getTabs().size()-3 ? UiLanguage.text("ARAÇLAR", "TOOLS") : switch (i) {
                    case 0 -> UiLanguage.text("GENEL", "GENERAL");
                    case 1 -> UiLanguage.text("HASTA İŞLEMLERİ", "PATIENT CARE");
                    case 3 -> UiLanguage.text("VERİ VE ANALİZ", "DATA & ANALYTICS");
                    case 6 -> UiLanguage.text("YÖNETİM", "ADMINISTRATION");
                    case 7 -> UiLanguage.text("HASTANE VE SEVK", "HOSPITAL & TRANSFER");
                    default -> null;
                };
                if (heading != null) {
                    Label label = new Label(heading);
                    label.getStyleClass().add("nav-heading");
                    headings.add(label);
                    menu.getChildren().add(label);
                }
                Tab tab = tabs.getTabs().get(i);
                ToggleButton button = new ToggleButton(tab.getText());
                button.getStyleClass().add("nav-item");
                button.setToggleGroup(group);
                button.setMaxWidth(Double.MAX_VALUE);
                button.setAlignment(Pos.CENTER_LEFT);
                button.setTooltip(new Tooltip(tab.getText()));
                button.setAccessibleText(tab.getText());
                button.setOnAction(e -> {
                    tabs.getSelectionModel().select(tab);
                    button.setSelected(true);
                });
                buttons.add(button);
                menu.getChildren().add(button);
            }
            tabs.getSelectionModel().selectedIndexProperty().addListener((obs, old, index) -> {
                int n = index.intValue();
                if (n >= 0 && n < buttons.size()) group.selectToggle(buttons.get(n));
            });
            if (!buttons.isEmpty()) group.selectToggle(buttons.get(0));
            menu.setPrefWidth(205);
            ScrollPane scroll = new ScrollPane(menu);
            scroll.setFitToWidth(true);
            scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scroll.getStyleClass().add("navigation-scroll");
            VBox wrapper = new VBox(scroll);
            VBox.setVgrow(scroll, Priority.ALWAYS);
            wrapper.setPrefWidth(220);
            wrapper.setMinWidth(220);
            collapse.setOnAction(e -> {
                boolean compact = wrapper.getPrefWidth() > 100;
                wrapper.setPrefWidth(compact ? 72 : 220);
                wrapper.setMinWidth(compact ? 72 : 220);
                menu.setPrefWidth(compact ? 56 : 205);
                for (int i = 0; i < buttons.size(); i++) {
                    buttons.get(i).setText(compact ? String.format("%02d", i + 1) : tabs.getTabs().get(i).getText());
                    buttons.get(i).setAlignment(compact ? Pos.CENTER : Pos.CENTER_LEFT);
                }
                for (Label heading : headings) {
                    heading.setVisible(!compact);
                    heading.setManaged(!compact);
                }
            });
            return wrapper;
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
                    new TableColumn<>(UiLanguage.text("Hasta Adı", "Patient Name"));

            nameColumn.setCellValueFactory(data ->
                    new SimpleStringProperty(
                            data.getValue().getName()
                    )
            );

            TableColumn<Patient, String> ageColumn =
                    new TableColumn<>(UiLanguage.text("Yaş", "Age"));

            ageColumn.setCellValueFactory(data ->
                    new SimpleStringProperty(
                            String.valueOf(
                                    data.getValue().getAge()
                            )
                    )
            );

            TableColumn<Patient, String> priorityColumn =
                    new TableColumn<>(UiLanguage.text("Öncelik", "Priority"));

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

                                            case "Kritik", "Critical" ->
                                                    "#dc2626";

                                            case "Acil", "Urgent" ->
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

            if (table == waitingTable) {
                TableColumn<Patient,String> eta = new TableColumn<>(UiLanguage.text("Tahmini bekleme (dk)", "Estimated wait (min)"));
                eta.setCellFactory(col -> new TableCell<>() {
                    @Override protected void updateItem(String item, boolean empty) {
                        super.updateItem(item,empty);
                        setText(empty || getIndex()<0 || getIndex()>=table.getItems().size() ? null : "~"+QueueEstimate.minutes(waitingPage,PAGE_SIZE,getIndex(),WorkspaceExtras.minutes(),WorkspaceExtras.desks()));
                    }
                });
                eta.setCellValueFactory(d -> new SimpleStringProperty(""));
                table.getColumns().add(eta);
            }
            for (var column : table.getColumns()) {
                column.setSortable(false);
            }

            table.setColumnResizePolicy(
                    TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
            );

            table.setPlaceholder(
                    new Label(UiLanguage.text("Hasta kaydı yok.", "No patient records."))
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

                text = UiLanguage.text("CANLI BAĞLANTI", "LIVE CONNECTION");
                color = "#4ade80";

            } else if (serverOnline) {

                text = UiLanguage.text("HTTP YEDEK BAĞLANTI", "HTTP FALLBACK");
                color = "#f59e0b";

            } else if (live) {

                text = "SYNCHRONIZING...";
                color = "#f59e0b";

            } else {

                text = "RECONNECTING...";
                color = "#f87171";
            }

            extras.connection(serverOnline);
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
                    UiLanguage.text("Sürüm sayacı: ", "Revision: ") + snapshot.revision()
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
                        UiLanguage.text("Bekleyen hasta yok", "No waiting patients")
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
            extras.snapshot(statistics.total(), statistics.critical(), statistics.completed(), displayedNextPatient);

            lastRefreshTime =
                    System.currentTimeMillis();

            updateConnectionLabel();
        }

        private String formatPage(
                ApiClient.PatientPage page
        ) {

            return UiLanguage.text("Sayfa ", "Page ") + (page.page() + 1)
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

                String message = UiLanguage.text("Sistem eşitlendi.", "System synchronized.");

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
                                    UiLanguage.text("Kayıt çakışması. Listeyi kontrol edin.", "Queue changed. Review the next patient.");
                        }
                    }

                    ApiClient.PagedHospitalSnapshot snapshot =
                            loadSnapshot(
                                    requestedWaitingPage,
                                    requestedCompletedPage
                            );

                    String finalMessage = message;
                    boolean success = operationCompleted;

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
                        if (operation != null) UiFeedback.show(statusLabel, success, finalMessage);
                    });

                } catch (
                        ApiClient.AuthenticationException e
                ) {

                    Platform.runLater(() -> {

                        if (!closed) {
                            if (operation != null) UiFeedback.show(statusLabel, false, UiFeedback.error(e));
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
                            if (operation != null) UiFeedback.show(statusLabel, false, UiFeedback.error(e));
                        }
                    });

                } catch (RuntimeException e) {

                    boolean completed = operationCompleted;

                    Platform.runLater(() -> {

                        if (closed) {
                            return;
                        }

                        if (operation == null || !(e instanceof IllegalArgumentException)) serverOnline = false;

                        updateConnectionLabel();

                        statusLabel.setText(

                                completed
                                ? "Operation completed, " +
                                  "but refresh failed."
                                : "Request failed. " +
                                  "Check the queue before retrying."
                        );

                        finishOperation();
                        if (operation != null) UiFeedback.show(statusLabel, false, completed ? UiLanguage.text("İşlem tamamlandı ancak liste yenilenemedi.", "Operation completed but refresh failed.") : UiFeedback.error(e));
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

                case 1 -> UiLanguage.text("Kritik", "Critical");
                case 2 -> UiLanguage.text("Acil", "Urgent");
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
            extras.close();
            if (smartTransferView != null) smartTransferView.shutdown();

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
