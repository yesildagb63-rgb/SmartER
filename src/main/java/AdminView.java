import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.Map;
import java.util.concurrent.*;
import java.util.function.Supplier;
public class AdminView extends VBox implements AutoCloseable {
    private final ApiClient api=new ApiClient();
    private final ExecutorService worker=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Admin-Worker");t.setDaemon(true);return t;});
    private final ListView<ApiClient.Staff> staff=new ListView<>();
    private final ListView<String> logs=new ListView<>();
    private final Label status=new Label(), stats=new Label();
    private final TextField name=new TextField(), tc=new TextField(), search=new TextField();
    private final PasswordField password=new PasswordField();
    private final ComboBox<String> role=new ComboBox<>();
    private int page=0,auditPage=0; private boolean closed=false,busy=false;
    private ApiClient.Staff[] current=new ApiClient.Staff[0];
    public AdminView() {
        super(10);setPadding(new Insets(15));staff.setMinHeight(220);logs.setMinHeight(180);
        name.setPromptText(UiLanguage.text("Örnek personel adı", "Demo staff name"));tc.setPromptText(UiLanguage.text("Örnek kimlik numarası", "Demo identity number"));password.setPromptText(UiLanguage.text("Şifre (en az 12 karakter)", "Password (12+ characters)"));search.setPromptText(UiLanguage.text("Sayfayı filtrele", "Filter current page"));
        role.getItems().addAll("DOCTOR","NURSE","RECEPTIONIST");role.getSelectionModel().selectFirst();
        role.setConverter(new javafx.util.StringConverter<String>() { public String toString(String s){return UiLanguage.role(s);} public String fromString(String s){return s;} });
        Button create=new Button(UiLanguage.text("Hesap Oluştur", "Create account")), refresh=new Button(UiLanguage.text("Yenile", "Refresh")), prev=new Button(UiLanguage.text("Önceki Personel", "Previous staff")), next=new Button(UiLanguage.text("Sonraki Personel", "Next staff")), toggle=new Button(UiLanguage.text("Etkinleştir / Devre Dışı Bırak", "Enable / Disable")), reset=new Button(UiLanguage.text("Şifreyi Sıfırla", "Reset password")), change=new Button(UiLanguage.text("Rolü Değiştir", "Change role")), ap=new Button(UiLanguage.text("Önceki Kayıtlar", "Previous logs")), an=new Button(UiLanguage.text("Sonraki Kayıtlar", "Next logs"));
        staff.setCellFactory(v->new ListCell<>() { protected void updateItem(ApiClient.Staff s,boolean empty){super.updateItem(s,empty);setText(empty||s==null?null:s.id()+" | "+s.fullName()+" | "+UiLanguage.role(s.role())+" | "+(s.enabled()?UiLanguage.text("Etkin", "Active"):UiLanguage.text("Devre dışı", "Disabled")));}});
        search.textProperty().addListener((o,a,b)->filter());
        create.setOnAction(e->{
            String n=name.getText().trim(),t=tc.getText().trim(),pw=password.getText(),r=role.getValue();
            if(n.isBlank()||n.length()>150){warn(UiLanguage.text("Geçerli personel adı girin.","Enter a valid staff name."));return;}
            if(!TcKimlikValidator.isValid(t)){warn(UiLanguage.text("Kimlik numarası doğrulama kuralına uymuyor.","Identity number fails validation."));return;}
            if(!validPassword(pw))return;
            if(r==null){warn(UiLanguage.text("Rol seçin.","Select a role."));return;}
            run(()->{api.createStaff(t,pw,n,r);return UiLanguage.text("Hesap oluşturuldu.","Account created.");},true);
        });
        refresh.setOnAction(e->run(()->UiLanguage.text("Yenilendi", "Refreshed")));prev.setOnAction(e->{if(!busy&&page>0){page--;run(()->UiLanguage.text("Yenilendi", "Refreshed"));}});next.setOnAction(e->{if(!busy&&current.length==50){page++;run(()->UiLanguage.text("Yenilendi", "Refreshed"));}});
        toggle.setOnAction(e->{var s=selected();if(s!=null)run(()->{api.changeStaff(s.id(),"status",Map.of("enabled",!s.enabled()));return UiLanguage.text("Hesap durumu güncellendi.","Status updated.");},true);});
        reset.setOnAction(e->{var s=selected();String pw=password.getText();if(s!=null&&validPassword(pw))run(()->{api.changeStaff(s.id(),"password",Map.of("password",pw));return UiLanguage.text("Şifre sıfırlandı.","Password reset.");},true);});
        change.setOnAction(e->{var s=selected();String r=role.getValue();if(s!=null&&r!=null)run(()->{api.changeStaff(s.id(),"role",Map.of("role",r));return UiLanguage.text("Rol güncellendi.","Role updated.");},true);});
        ap.setOnAction(e->{if(!busy&&auditPage>0){auditPage--;run(()->UiLanguage.text("Yenilendi", "Refreshed"));}});an.setOnAction(e->{if(!busy&&logs.getItems().size()==50){auditPage++;run(()->UiLanguage.text("Yenilendi", "Refreshed"));}});
        FlowPane form=new FlowPane(8,8,name,tc,password,role,create);FlowPane actions=new FlowPane(8,8,refresh,prev,next,toggle,reset,change);
        getChildren().addAll(new Label(UiLanguage.text("Yönetim Merkezi | Yalnızca örnek hesaplar", "Admin Control Center | Demo accounts only")),stats,EnrollmentView.adminButton(),form,status,new Label(UiLanguage.text("Durum, rol veya şifre değiştirmek için personel seçin.","Select staff to change status, role or password.")),search,staff,actions,new Label(UiLanguage.text("Denetim Kayıtları", "Audit logs")),logs,new HBox(8,ap,an));
        VBox.setVgrow(staff,Priority.ALWAYS);VBox.setVgrow(logs,Priority.ALWAYS);run(()->UiLanguage.text("Hazır", "Ready"));
    }
    private void filter(){String q=search.getText().toLowerCase(java.util.Locale.ROOT);staff.getItems().setAll(java.util.Arrays.stream(current).filter(s->(s.fullName()+" "+s.role()+" "+s.id()).toLowerCase(java.util.Locale.ROOT).contains(q)).toList());}
    private void warn(String msg){status.setText(msg);UiFeedback.show(this,false,msg);}
    private ApiClient.Staff selected(){var s=staff.getSelectionModel().getSelectedItem();if(s==null)warn(UiLanguage.text("Önce personel seçin.","Select a staff member first."));return s;}
    private boolean validPassword(String pw){if(pw.length()<12||pw.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72){warn(UiLanguage.text("Şifre en az 12 karakter ve en fazla 72 UTF-8 bayt olmalıdır.","Password must be at least 12 characters and at most 72 UTF-8 bytes."));return false;}return true;}
    private void run(Supplier<String> op){run(op,false);}
    private void run(Supplier<String> op,boolean mutation){
        if(closed)return;if(busy){if(mutation)warn(UiLanguage.text("İşlem sürüyor, bekleyin.","Please wait for the current request."));return;}
        busy=true;status.setText(UiLanguage.text("İşlem sürüyor...","Working..."));int p=page,a=auditPage;
        worker.submit(()->{boolean committed=false;try{
            String msg=op.get();committed=mutation;var data=api.staff(p);var entries=api.audit(a);
            Platform.runLater(()->{if(closed)return;busy=false;current=data.users();filter();stats.setText(UiLanguage.text("Toplam: ", "Total: ")+data.total()+UiLanguage.text(" | Etkin: ", " | Enabled: ")+data.active()+UiLanguage.text(" | Doktor: ", " | Doctors: ")+data.doctors()+UiLanguage.text(" | Hemşire: ", " | Nurses: ")+data.nurses()+UiLanguage.text(" | Kayıt görevlisi: ", " | Reception: ")+data.reception()+UiLanguage.text(" | Sayfa ", " | Page ")+(p+1));logs.getItems().setAll(java.util.Arrays.stream(entries).map(x->x.createdAt()+UiLanguage.text(" | Kullanıcı ", " | User ")+x.userId()+" | "+x.action()+UiLanguage.text(" | Hedef ", " | Target ")+x.targetId()+" | "+x.success()).toList());status.setText(msg);if(mutation){password.clear();UiFeedback.show(this,true,msg);}});
        }catch(RuntimeException e){boolean done=committed;Platform.runLater(()->{if(!closed){busy=false;if(done)password.clear();warn(done?UiLanguage.text("İşlem tamamlandı ancak liste yenilenemedi.","Operation completed but refresh failed."):UiFeedback.error(e));}});}});
    }
    public void close(){closed=true;worker.shutdownNow();password.clear();tc.clear();staff.getItems().clear();logs.getItems().clear();}
}
