import javafx.scene.Node;
import javafx.scene.control.Alert;

final class UiFeedback {
    private UiFeedback() {}
    static void show(Node owner, boolean ok, String message) {
        Alert alert = new Alert(ok ? Alert.AlertType.INFORMATION : Alert.AlertType.WARNING);
        if (owner.getScene() != null && owner.getScene().getWindow() != null)
            alert.initOwner(owner.getScene().getWindow());
        alert.setTitle(UiLanguage.text("SmartER Bildirim", "SmartER Notification"));
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.show();
    }
    static String error(RuntimeException e) {
        if (e instanceof ApiClient.AuthenticationException) return UiLanguage.text("Oturum sona erdi. Yeniden giriş yapın.", "Session expired. Sign in again.");
        if (e instanceof ApiClient.AuthorizationException) return UiLanguage.text("Bu işlem için yetkiniz yok.", "Permission denied.");
        if (e instanceof ApiClient.ConflictException) return UiLanguage.text("Kayıt çakışması. Yenileyip kontrol edin.", "Record conflict. Refresh and check.");
        if (e instanceof IllegalArgumentException) return UiLanguage.text("Sunucu bilgileri kabul etmedi. Alanları ve mevcut kayıtları kontrol edin.", "Server rejected the data. Check fields and existing records.");
        return UiLanguage.text("İstek tamamlanamadı. Tekrar denemeden önce kayıtları kontrol edin.", "Request could not be confirmed. Check records before retrying.");
    }
}
