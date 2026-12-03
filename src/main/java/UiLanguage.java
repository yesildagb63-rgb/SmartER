import java.util.prefs.Preferences;
final class UiLanguage {
    private static final Preferences PREFS = Preferences.userNodeForPackage(UiLanguage.class);
    private static volatile boolean turkish = !"en".equals(PREFS.get("smarter.ui.language", "tr"));
    static boolean isTurkish() { return turkish; }
    static String text(String tr, String en) { return turkish ? tr : en; }
    static void setTurkish(boolean value) { turkish = value; PREFS.put("smarter.ui.language", value ? "tr" : "en"); }
    static void toggle() { setTurkish(!turkish); }
    static String role(String value) { if (value == null || !turkish) return value; return switch(value) { case "ADMIN" -> "Yönetici"; case "DOCTOR" -> "Doktor"; case "NURSE" -> "Hemşire"; case "RECEPTIONIST" -> "Kayıt görevlisi"; default -> value; }; }
}
