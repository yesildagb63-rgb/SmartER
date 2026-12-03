
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class LoginTest extends Application {

    private LoginView loginView;

    @Override
    public void start(Stage stage) {

        showLogin(stage);

        stage.setTitle("SmartER 3.0 - Staff Authentication");
        stage.setMinWidth(950);
        stage.setMinHeight(650);
        stage.show();
    }

    private void showLogin(Stage stage) {

        SessionManager.logout();

        if (loginView != null) {
            loginView.shutdown();
        }

        loginView = new LoginView(user -> {

            loginView.shutdown();

            Label title = new Label("LOGIN SUCCESSFUL");

            title.setStyle(
                    "-fx-font-size: 30px;" +
                    "-fx-font-weight: bold;" +
                    "-fx-text-fill: #22c55e;"
            );

            Label information = new Label(
                    "Welcome: " + user.fullName() +
                    "\nRole: " + user.role() +
                    "\nUser ID: " + user.id() +
                    "\nSession: " +
                    SessionManager.getRemainingSeconds() +
                    " seconds"
            );

            information.setStyle(
                    "-fx-text-fill: #e2e8f0;" +
                    "-fx-font-size: 18px;"
            );

            Button logout = new Button("Sign Out");

            logout.setOnAction(e -> showLogin(stage));

            VBox success = new VBox(
                    25, title, information, logout
            );

            success.setAlignment(Pos.CENTER);

            success.setStyle(
                    "-fx-background-color: #0b1424;"
            );

            stage.setScene(
                    new Scene(success, 1100, 700)
            );
        });

        stage.setScene(
                new Scene(loginView.createView(), 1100, 700)
        );
    }

    @Override
    public void stop() {

        if (loginView != null) {
            loginView.shutdown();
        }

        SessionManager.logout();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
