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
        super(10);setPadding(new Insets(15));
        name.setPromptText("Demo staff name");tc.setPromptText("Demo identity number");password.setPromptText("Password (12+ characters)");search.setPromptText("Filter current page");
        role.getItems().addAll("DOCTOR","NURSE","RECEPTIONIST");role.getSelectionModel().selectFirst();
        Button create=new Button("Create account"), refresh=new Button("Refresh"), prev=new Button("Previous staff"), next=new Button("Next staff"), toggle=new Button("Enable / Disable"), reset=new Button("Reset password"), change=new Button("Change role"), ap=new Button("Previous logs"), an=new Button("Next logs");
        staff.setCellFactory(v->new ListCell<>() { protected void updateItem(ApiClient.Staff s,boolean empty){super.updateItem(s,empty);setText(empty||s==null?null:s.id()+" | "+s.fullName()+" | "+s.role()+" | "+(s.enabled()?"Active":"Disabled"));}});
        search.textProperty().addListener((o,a,b)->filter());
        create.setOnAction(e->{String n=name.getText(),t=tc.getText(),pw=password.getText(),r=role.getValue();password.clear();run(()->{api.createStaff(t,pw,n,r);return "Account created";});});
        refresh.setOnAction(e->run(()->"Refreshed"));prev.setOnAction(e->{if(!busy&&page>0){page--;run(()->"Refreshed");}});next.setOnAction(e->{if(!busy&&current.length==50){page++;run(()->"Refreshed");}});
        toggle.setOnAction(e->{var s=staff.getSelectionModel().getSelectedItem();if(s!=null)run(()->{api.changeStaff(s.id(),"status",Map.of("enabled",!s.enabled()));return "Status updated";});});
        reset.setOnAction(e->{var s=staff.getSelectionModel().getSelectedItem();String pw=password.getText();password.clear();if(s!=null)run(()->{api.changeStaff(s.id(),"password",Map.of("password",pw));return "Password reset";});});
        change.setOnAction(e->{var s=staff.getSelectionModel().getSelectedItem();String r=role.getValue();if(s!=null)run(()->{api.changeStaff(s.id(),"role",Map.of("role",r));return "Role updated";});});
        ap.setOnAction(e->{if(!busy&&auditPage>0){auditPage--;run(()->"Refreshed");}});an.setOnAction(e->{if(!busy&&logs.getItems().size()==50){auditPage++;run(()->"Refreshed");}});
        FlowPane form=new FlowPane(8,8,name,tc,password,role,create);FlowPane actions=new FlowPane(8,8,refresh,prev,next,toggle,reset,change);
        getChildren().addAll(new Label("Admin Control Center | Demo accounts only"),stats,form,new Label("Select staff to change status, role or password. Use the password field for resets."),search,staff,actions,new Label("Audit logs"),logs,new HBox(8,ap,an),status);
        VBox.setVgrow(staff,Priority.ALWAYS);VBox.setVgrow(logs,Priority.ALWAYS);run(()->"Ready");
    }
    private void filter(){String q=search.getText().toLowerCase(java.util.Locale.ROOT);staff.getItems().setAll(java.util.Arrays.stream(current).filter(s->(s.fullName()+" "+s.role()+" "+s.id()).toLowerCase(java.util.Locale.ROOT).contains(q)).toList());}
    private void run(Supplier<String> op){if(closed||busy)return;busy=true;status.setText("Working...");int p=page,a=auditPage;worker.submit(()->{try{String msg=op.get();var data=api.staff(p);var entries=api.audit(a);Platform.runLater(()->{if(closed)return;current=data.users();filter();stats.setText("Total: "+data.total()+" | Enabled: "+data.active()+" | Doctors: "+data.doctors()+" | Nurses: "+data.nurses()+" | Reception: "+data.reception()+" | Page "+(p+1));logs.getItems().setAll(java.util.Arrays.stream(entries).map(x->x.createdAt()+" | User "+x.userId()+" | "+x.action()+" | Target "+x.targetId()+" | "+x.success()).toList());status.setText(msg);busy=false;});}catch(RuntimeException e){Platform.runLater(()->{if(!closed){status.setText("Request failed: "+e.getMessage()+". Refresh before retrying.");busy=false;}});}});}
    public void close(){closed=true;worker.shutdownNow();password.clear();tc.clear();staff.getItems().clear();logs.getItems().clear();}
}
