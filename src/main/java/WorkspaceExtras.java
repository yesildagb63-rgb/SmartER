import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.stage.Stage;
import javafx.collections.FXCollections;
import java.util.prefs.Preferences;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

final class WorkspaceExtras {
    private static final Preferences P=Preferences.userNodeForPackage(WorkspaceExtras.class);
    private final ListView<String> events=new ListView<>();
    private final Label call=new Label(), callStatus=new Label(), estimate=new Label();
    private Stage screen;
    private Integer next, announced;
    private boolean online, initialized;
    private int total, critical, completed;
    private final Runnable refreshTable;
    WorkspaceExtras(Runnable refreshTable){this.refreshTable=refreshTable;}
    static String t(String tr,String en){return UiLanguage.text(tr,en);}
    static int minutes(){return Math.max(1,Math.min(60,P.getInt("serviceMinutes",10)));}
    static int desks(){return Math.max(1,Math.min(20,P.getInt("desks",1)));}
    void notifyEvent(String message){events.getItems().add(0,LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))+"  |  "+message);if(events.getItems().size()>200)events.getItems().remove(200,events.getItems().size());}
    void connection(boolean value){if(online!=value){online=value;notifyEvent(value?t("Sunucu bağlantısı kuruldu","Server connected"):t("Sunucu bağlantısı kesildi","Server disconnected"));}if(!value){next=null;announced=null;}render();}
    void snapshot(int n,int c,int done,Patient patient){if(initialized){if(n>total)notifyEvent(t("Yeni hasta kaydı: ","New patient registrations: ")+(n-total));if(c>critical)notifyEvent(t("Kritik hasta sayısı arttı: ","Critical count increased: ")+(c-critical));if(done>completed)notifyEvent(t("Tamamlanan hasta: ","Completed patients: ")+(done-completed));}initialized=true;total=n;critical=c;completed=done;Integer id=patient==null?null:patient.getId();if(!java.util.Objects.equals(next,id))announced=null;next=id;render();}
    private void render(){call.setText(!online?t("BAĞLANTI YOK","OFFLINE"):announced==null?t("ÇAĞRI BEKLENİYOR","WAITING FOR CALL"):"#"+announced);callStatus.setText(next==null?t("Sırada hasta yok veya bağlantı yok","No next patient or offline"):t("Sıradaki numara: ","Next number: ")+next);estimate.setText(t("Varsayım: ","Assumption: ")+minutes()+t(" dk / hasta, "," min / patient, ")+desks()+t(" hizmet noktası"," service desks"));}
    private VBox panel(String title){Label h=new Label(title);h.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");VBox v=new VBox(14,h);v.setPadding(new Insets(24));return v;}
    javafx.scene.Node notifications(){VBox v=panel(t("Bildirim Merkezi","Notification Center"));Button clear=new Button(t("Temizle","Clear"));clear.setOnAction(e->events.getItems().clear());v.getChildren().addAll(new Label(t("Bu oturumdaki olaylar (en fazla 200)","Events in this session (up to 200)")),clear,events);VBox.setVgrow(events,Priority.ALWAYS);return v;}
    javafx.scene.Node calls(){VBox v=panel(t("Canlı Hasta Çağrı","Live Patient Call"));Button announce=new Button(t("Sıradaki numarayı çağır","Call next number"));announce.setDisable(!SessionManager.canTreatPatient()&&!SessionManager.canRegisterPatient());announce.setOnAction(e->{if(!online||next==null){notifyEvent(t("Çağrılacak hasta yok","No patient to call"));return;}announced=next;notifyEvent(t("Çağrılan sıra: #","Called number: #")+announced);render();if(P.getBoolean("sound",true))try{java.awt.Toolkit.getDefaultToolkit().beep();}catch(RuntimeException ignored){}});Button open=new Button(t("Çağrı ekranını aç","Open call display"));open.setOnAction(e->openScreen());v.getChildren().addAll(new Label(t("Çağrı tedavi işlemi değildir; sıra değişmez.","Calling does not treat or remove a patient.")),callStatus,announce,open);render();return v;}
    private void openScreen(){if(screen!=null){screen.toFront();return;}screen=new Stage();Label big=new Label();big.textProperty().bind(call.textProperty());big.setStyle("-fx-font-size: 76px; -fx-text-fill: white; -fx-font-weight: bold;");Label brand=new Label("SmartER");brand.setStyle("-fx-font-size: 36px; -fx-text-fill: #5eead4;");VBox v=new VBox(35,brand,big);v.setAlignment(Pos.CENTER);v.setStyle("-fx-background-color: #101827;");screen.setScene(new Scene(v,1000,600));screen.setTitle(t("Hasta çağrı ekranı","Patient call display"));screen.setOnHidden(e->{big.textProperty().unbind();screen=null;});screen.show();screen.setFullScreen(true);}
    javafx.scene.Node settings(Runnable language, Runnable theme){VBox v=panel(t("Ayarlar Merkezi","Settings"));Label profile=new Label(SessionManager.getFullName()+" | "+UiLanguage.role(SessionManager.getRole()));CheckBox dark=new CheckBox(t("Koyu tema","Dark theme"));dark.setSelected(P.getBoolean("dark",false));dark.setOnAction(e->{P.putBoolean("dark",dark.isSelected());theme.run();});CheckBox sound=new CheckBox(t("Çağrı sesi","Call sound"));sound.setSelected(P.getBoolean("sound",true));sound.setOnAction(e->P.putBoolean("sound",sound.isSelected()));ComboBox<Integer> font=new ComboBox<>(FXCollections.observableArrayList(12,14,16,18));font.setValue(P.getInt("font",14));font.setOnAction(e->{P.putInt("font",font.getValue());theme.run();});Spinner<Integer> mins=new Spinner<>(1,60,minutes()), stations=new Spinner<>(1,20,desks());mins.valueProperty().addListener((o,a,b)->{P.putInt("serviceMinutes",b);refreshTable.run();render();});stations.valueProperty().addListener((o,a,b)->{P.putInt("desks",b);refreshTable.run();render();});Button lang=new Button(t("English","Türkçe"));lang.setOnAction(e->language.run());v.getChildren().addAll(profile,dark,sound,new HBox(12,new Label(t("Yazı boyutu","Font size")),font),lang,new Separator(),new Label(t("Bekleme tahmini — eğitim simülasyonu","Wait estimate — educational simulation")),new HBox(12,new Label(t("Hasta başına dakika","Minutes per patient")),mins),new HBox(12,new Label(t("Hizmet noktası","Service desks")),stations),estimate,new Label(t("Tahmin gerçek tedavi süresi değildir; yeni öncelikli hastalar sırayı değiştirebilir.","Not a clinical prediction; new priority arrivals can change the queue.")));render();ScrollPane s=new ScrollPane(v);s.setFitToWidth(true);return s;}
    static void applyTheme(Scene scene){if(scene==null)return;String url=WorkspaceExtras.class.getResource("/extras-dark.css").toExternalForm();scene.getStylesheets().remove(url);if(P.getBoolean("dark",false))scene.getStylesheets().add(url);scene.getRoot().setStyle("-fx-background-color: "+(P.getBoolean("dark",false)?"#182335":"#eef2f7")+"; -fx-font-size: "+P.getInt("font",14)+"px;");}
    void close(){if(screen!=null)screen.close();events.getItems().clear();}
}
