
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polyline;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class LoginView {

    private final ApiClient api = new ApiClient();

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor(r -> {
                Thread thread = new Thread(r, "SmartER-Login");
                thread.setDaemon(true);
                return thread;
            });

    private final TextField identityField = new TextField();
    private final PasswordField passwordField = new PasswordField();
    private final TextField visiblePassword = new TextField();

    private final Button loginButton =
            new Button(UiLanguage.text("Güvenli Giriş", "Secure Sign In"));

    private final CheckBox showPassword =
            new CheckBox(UiLanguage.text("Şifreyi Göster", "Show password"));

    private final Label statusLabel = new Label();
    private final Label serverLabel =
            new Label(UiLanguage.text("Sunucu kontrol ediliyor...", "Checking server..."));

    private final ProgressIndicator progress =
            new ProgressIndicator();

    private final Consumer<ApiClient.UserData> onLoginSuccess;

    private boolean busy = false;
    private volatile boolean closed = false;

    public LoginView(
            Consumer<ApiClient.UserData> onLoginSuccess) {

        this.onLoginSuccess = onLoginSuccess;
    }

    public Parent createView() {

        BorderPane root = new BorderPane();

        root.setStyle(
                "-fx-background-color: #101827;" +
                "-fx-font-family: 'Segoe UI';"
        );

        root.setTop(createHeader());

        HBox content = new HBox(0);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(24, 42, 24, 42));

        VBox information = createInformationPanel();
        VBox login = createLoginPanel();

        HBox.setHgrow(information, Priority.ALWAYS);
        HBox.setHgrow(login, Priority.ALWAYS);

        content.getChildren().addAll(information, login);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true); scroll.setFitToHeight(true);
        scroll.setStyle("-fx-background: #101827; -fx-background-color: #101827;");
        root.setCenter(scroll);

        Label footer = new Label(
                UiLanguage.text("SmartER 4.1 | Eğitim simülasyonu | Yetkili personel", "SmartER 4.1 | Educational simulation | Authorized personnel")
        );

        footer.setStyle(
                "-fx-text-fill: #64748b;" +
                "-fx-font-size: 12px;"
        );

        BorderPane.setAlignment(footer, Pos.CENTER);
        BorderPane.setMargin(footer, new Insets(20));

        root.setBottom(footer);

        checkServer();

        return root;
    }

    // ================= HEADER =================

    private HBox createHeader() {

        Label brand = new Label("SmartER");

        brand.setStyle(
                "-fx-font-size: 30px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #2dd4bf;"
        );

        Label subtitle = new Label(
                UiLanguage.text("AKILLI ACİL SERVİS YÖNETİM SİSTEMİ", "SMART EMERGENCY MANAGEMENT SYSTEM")
        );

        subtitle.setStyle(
                "-fx-font-size: 10px;" +
                "-fx-text-fill: #94a3b8;"
        );

        VBox branding = new VBox(3, brand, subtitle);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        serverLabel.setStyle(
                "-fx-text-fill: #f59e0b;" +
                "-fx-font-weight: bold;"
        );

        Button retryButton = new Button(UiLanguage.text("Bağlantıyı Kontrol Et", "Check Connection"));

        retryButton.setStyle(
                "-fx-background-color: #1e293b;" +
                "-fx-text-fill: #e2e8f0;" +
                "-fx-background-radius: 8;" +
                "-fx-cursor: hand;"
        );

        retryButton.setOnAction(e -> checkServer());

        HBox header = new HBox(
                15, branding, spacer,
                serverLabel, retryButton
        );

        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(22, 30, 22, 30));

        header.setStyle(
                "-fx-background-color: #101c2e;" +
                "-fx-border-color: transparent transparent " +
                "#253449 transparent;"
        );

        return header;
    }

    // ================= INFORMATION =================

    private VBox createInformationPanel() {

        VBox panel = new VBox(20);

        panel.setAlignment(Pos.CENTER_LEFT);
        panel.setPrefWidth(480);
        panel.setPadding(new Insets(38));
        panel.setStyle("-fx-background-color: linear-gradient(to bottom right, #0e7490, #172554); -fx-background-radius: 24 0 0 24;");
        panel.setMaxWidth(560);

        Polyline heartbeat = new Polyline(
                0, 65,
                55, 65,
                75, 35,
                95, 95,
                125, 5,
                155, 110,
                180, 45,
                200, 65,
                340, 65
        );

        heartbeat.setStroke(Color.web("#2dd4bf"));
        heartbeat.setStrokeWidth(3.5);
        heartbeat.setFill(Color.TRANSPARENT);

        Label headline = new Label(
                UiLanguage.text("Her saniye\nönemlidir.", "Every second\nmatters.")
        );

        headline.setStyle(
                "-fx-font-size: 44px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #f8fafc;"
        );

        Label description = new Label(
                UiLanguage.text("Akıllı acil servis yönetimi ", "Intelligent emergency management ") +
                UiLanguage.text("modern hastaneler için.", "for modern hospitals.")
        );

        description.setWrapText(true);

        description.setStyle(
                "-fx-font-size: 17px;" +
                "-fx-text-fill: #94a3b8;"
        );

        panel.getChildren().addAll(
                heartbeat,
                headline,
                description,
                createFeature(UiLanguage.text("Canlı hasta takibi", "Real-time patient monitoring")),
                createFeature(UiLanguage.text("Akıllı öncelik yönetimi", "Intelligent priority management")),
                createFeature(UiLanguage.text("Güvenli personel girişi", "Secure staff authentication")),
                createFeature(UiLanguage.text("Gelişmiş hastane analizleri", "Advanced hospital analytics")),
                createFeature(UiLanguage.text("Yüksek performanslı veri yapıları", "High-performance data structures"))
        );

        return panel;
    }

    private HBox createFeature(String text) {

        Label check = new Label("\u2713");

        check.setStyle(
                "-fx-text-fill: #2dd4bf;" +
                "-fx-font-size: 17px;" +
                "-fx-font-weight: bold;"
        );

        Label feature = new Label(text);

        feature.setStyle(
                "-fx-text-fill: #cbd5e1;" +
                "-fx-font-size: 14px;"
        );

        HBox row = new HBox(12, check, feature);
        row.setAlignment(Pos.CENTER_LEFT);

        return row;
    }

    // ================= LOGIN FORM =================

    private VBox createLoginPanel() {

        VBox card = new VBox(15);

        card.setPadding(new Insets(36));
        card.setPrefWidth(420);
        card.setMaxWidth(480);
        card.setAlignment(Pos.CENTER_LEFT);

        card.setStyle(
                "-fx-background-color: #ffffff;" +
                "-fx-background-radius: 0 24 24 0;" +
                "-fx-border-color: #cbd5e1;" +
                "-fx-border-radius: 0 24 24 0;"
        );

        Label security = new Label(UiLanguage.text("GÜVENLİ PERSONEL ERİŞİMİ", "SECURE STAFF ACCESS"));

        security.setStyle(
                "-fx-text-fill: #0e7490;" +
                "-fx-font-size: 12px;" +
                "-fx-font-weight: bold;"
        );

        Label title = new Label(UiLanguage.text("Hoş Geldiniz", "Welcome back"));

        title.setStyle(
                "-fx-font-size: 32px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #0f172a;"
        );

        Label subtitle = new Label(
                UiLanguage.text("Hastane hesabınıza giriş yapın.", "Sign in to your hospital account.")
        );

        subtitle.setStyle(
                "-fx-text-fill: #475569;" +
                "-fx-font-size: 14px;"
        );

        identityField.setPromptText(
                UiLanguage.text("11 haneli kimlik numarası", "11-digit identity number")
        );

        identityField.setTextFormatter(
                new TextFormatter<String>(change -> {

                    String value =
                            change.getControlNewText();

                    if (value.matches("[0-9]{0,11}")) {
                        return change;
                    }

                    return null;
                })
        );

        styleInput(identityField);

        passwordField.setPromptText(UiLanguage.text("Şifrenizi girin", "Enter your password"));
        visiblePassword.setPromptText(UiLanguage.text("Şifrenizi girin", "Enter your password"));

        styleInput(passwordField);
        styleInput(visiblePassword);

        visiblePassword.textProperty()
                .bindBidirectional(
                        passwordField.textProperty()
                );

        visiblePassword.visibleProperty()
                .bind(showPassword.selectedProperty());

        visiblePassword.managedProperty()
                .bind(showPassword.selectedProperty());

        passwordField.visibleProperty()
                .bind(showPassword.selectedProperty().not());

        passwordField.managedProperty()
                .bind(showPassword.selectedProperty().not());

        StackPane passwordContainer = new StackPane(
                passwordField, visiblePassword
        );

        showPassword.setStyle(
                "-fx-text-fill: #475569;" +
                "-fx-font-size: 12px;"
        );

        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setPrefHeight(48);
        loginButton.setDefaultButton(true);

        loginButton.setStyle(
                "-fx-background-color: #0891b2;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 15px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 9;" +
                "-fx-cursor: hand;"
        );

        loginButton.setOnAction(e -> login());

        progress.setPrefSize(22, 22);
        progress.setMaxSize(22, 22);
        progress.setVisible(false);
        progress.setManaged(false);

        statusLabel.setWrapText(true);
        statusLabel.setMaxWidth(Double.MAX_VALUE);

        HBox status = new HBox(10, progress, statusLabel);
        status.setAlignment(Pos.CENTER_LEFT);

        Label notice = new Label(
                UiLanguage.text("Yalnızca yetkili hastane personeli.\n", "Authorized hospital personnel only.\n") +
                UiLanguage.text("Yalnızca örnek hesapları kullanın.", "Use demonstration accounts only.")
        );

        notice.setWrapText(true);

        notice.setStyle(
                "-fx-text-fill: #64748b;" +
                "-fx-font-size: 11px;"
        );

        card.getChildren().addAll(
                security,
                title,
                subtitle,
                createLabel(UiLanguage.text("T.C. Kimlik Numarası", "T.C. Identity Number")),
                identityField,
                createLabel(UiLanguage.text("Şifre", "Password")),
                passwordContainer,
                showPassword,
                loginButton,
                EnrollmentView.registrationButton(),
                status,
                notice
        );

        return card;
    }

    private Label createLabel(String text) {

        Label label = new Label(text);

        label.setStyle(
                "-fx-text-fill: #334155;" +
                "-fx-font-size: 13px;" +
                "-fx-font-weight: bold;"
        );

        return label;
    }

    private void styleInput(TextField field) {

        field.setPrefHeight(46);
        field.setMaxWidth(Double.MAX_VALUE);

        field.setStyle(
                "-fx-background-color: #f1f5f9;" +
                "-fx-text-fill: #0f172a;" +
                "-fx-prompt-text-fill: #64748b;" +
                "-fx-border-color: #cbd5e1;" +
                "-fx-border-radius: 8;" +
                "-fx-background-radius: 8;" +
                "-fx-font-size: 14px;" +
                "-fx-padding: 10;"
        );
    }

    // ================= SERVER CONNECTION =================

    private void checkServer() {

        if (closed || busy) {
            return;
        }

        serverLabel.setText(UiLanguage.text("Sunucu kontrol ediliyor...", "Checking server..."));

        executor.submit(() -> {

            boolean online = api.isOnline();

            Platform.runLater(() -> {

                if (closed) {
                    return;
                }

                serverLabel.setText(
                        online
                                ? UiLanguage.text("● Sunucu çevrimiçi", "● Server Online")
                                : UiLanguage.text("● Sunucu çevrimdışı", "● Server Offline")
                );

                serverLabel.setStyle(
                        "-fx-font-weight: bold;" +
                        "-fx-text-fill: " +
                        (online ? "#22c55e;" : "#ef4444;")
                );
            });
        });
    }

    // ================= AUTHENTICATION =================

    private void login() {

        if (busy || closed) {
            return;
        }

        String identity = identityField.getText().trim();
        String password = passwordField.getText();

        if (!TcKimlikValidator.isValid(identity)) {

            showStatus(
                    UiLanguage.text("Geçerli 11 haneli kimlik numarası girin.", "Enter a valid 11-digit identity number."),
                    false
            );

            return;
        }

        if (password.isBlank()) {

            showStatus(
                    UiLanguage.text("Lütfen şifrenizi girin.", "Please enter your password."),
                    false
            );

            return;
        }

        setBusy(true);

        showStatus(UiLanguage.text("Kimlik doğrulanıyor...", "Authenticating..."), true);

        executor.submit(() -> {

            try {

                ApiClient.UserData user =
                        api.login(identity, password);

                Platform.runLater(() -> {

                    if (closed) {
                        SessionManager.logout();
                        return;
                    }

                    passwordField.clear();

                    showStatus(
                            UiLanguage.text("Hoş geldiniz, ", "Welcome, ") + user.fullName(),
                            true
                    );

                    setBusy(false);

                    onLoginSuccess.accept(user);
                });

            } catch (RuntimeException exception) {

                Platform.runLater(() -> {

                    if (closed) {
                        return;
                    }

                    passwordField.clear();

                    String message = UiFeedback.error(exception);

                    showStatus(
                            message == null
                                    ? UiLanguage.text("Kimlik doğrulama başarısız.", "Authentication failed.")
                                    : message,
                            false
                    );

                    setBusy(false);
                });
            }
        });
    }

    private void showStatus(String message, boolean success) {

        statusLabel.setText(message);

        statusLabel.setStyle(
                "-fx-font-size: 12px;" +
                "-fx-text-fill: " +
                (success ? "#047857;" : "#b91c1c;")
        );
    }

    private void setBusy(boolean value) {

        busy = value;

        loginButton.setDisable(value);
        identityField.setDisable(value);
        passwordField.setDisable(value);
        visiblePassword.setDisable(value);
        showPassword.setDisable(value);

        progress.setVisible(value);
        progress.setManaged(value);

        loginButton.setText(
                value ? UiLanguage.text("Giriş yapılıyor...", "Signing in...") : UiLanguage.text("Güvenli Giriş", "Secure Sign In")
        );
    }

    public void shutdown() {

        closed = true;

        passwordField.clear();

        executor.shutdownNow();
    }
}
