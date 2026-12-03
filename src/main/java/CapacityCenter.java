import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.util.*;
/** Shared workspace simulation only. No actual hospital capacity data. */
public final class CapacityCenter extends VBox {
 public record Capacity(int beds,int doctors,int icu) { public boolean available(){return beds>0&&doctors>0;} }
 private final Map<String,Capacity> values=new HashMap<>();
 private final List<Runnable> listeners=new ArrayList<>();
 public void onChange(Runnable listener){listeners.add(listener);}
 private void changed(){listeners.forEach(Runnable::run);}
 public void toggle(String id){persist(id,available(id)?new Capacity(0,0,0):new Capacity(12,4,2));}
 private final ComboBox<HospitalDiscovery.Hospital> hospitals=new ComboBox<>();
 private final Spinner<Integer> beds=new Spinner<>(0,10000,0),doctors=new Spinner<>(0,1000,0),icu=new Spinner<>(0,1000,0);
 private final Label status=new Label(UiLanguage.text("Önce Akıllı Sevk bölümünde hastane arayın. Tüm kapasite değerleri kurgusal simülasyon verileridir.", "Search hospitals in Smart Transfer first. All capacities are fictional demo values, not actual hospital availability."));
 public CapacityCenter(){super(12);setPadding(new Insets(15));status.setWrapText(true);hospitals.setMaxWidth(Double.MAX_VALUE);hospitals.valueProperty().addListener((o,a,h)->{if(h!=null){var c=capacity(h.id());beds.getValueFactory().setValue(c.beds());doctors.getValueFactory().setValue(c.doctors());icu.getValueFactory().setValue(c.icu());}});var save=new Button(UiLanguage.text("Simülasyon Kapasitesini Kaydet", "Save simulated capacity"));save.setOnAction(e->{var h=hospitals.getValue();if(h!=null){persist(h.id(),new Capacity(beds.getValue(),doctors.getValue(),icu.getValue()));}});getChildren().addAll(new Label(UiLanguage.text("Kapasite Merkezi | Yalnızca simülasyon", "Capacity Center | Simulation only")),hospitals,new FlowPane(8,8,new Label(UiLanguage.text("Boş Yatak", "Free beds")),beds,new Label(UiLanguage.text("Doktorlar", "Doctors")),doctors,new Label(UiLanguage.text("Yoğun Bakım Yatakları", "ICU beds")),icu),save,status); var reload=new Button(UiLanguage.text("Kayıtlı Kapasiteleri Yenile", "Reload saved capacities"));reload.setOnAction(e->reload());getChildren().add(reload);reload();}
 public void apply(TransferOperations.Entry e){values.put(e.id(),new Capacity(e.beds(),e.doctors(),e.icu()));changed();}
 private void persist(String id,Capacity c){try{apply(TransferOpsClient.call("capacity",new TransferOperations.Entry(id,c.beds(),c.doctors(),c.icu()),TransferOperations.Entry.class));status.setText(UiLanguage.text("Simülasyon kapasitesi PostgreSQL'e kaydedildi.", "Saved simulated capacity in PostgreSQL"));}catch(Exception ex){status.setText(ex.getMessage());}}
 public void reload(){try{var rows=TransferOpsClient.call("capacity",null,TransferOperations.Entry[].class);values.clear();for(var e:rows)values.put(e.id(),new Capacity(e.beds(),e.doctors(),e.icu()));changed();status.setText(UiLanguage.text("Kayıtlı simülasyon kapasiteleri yüklendi.", "Saved simulated capacities loaded"));}catch(Exception ex){status.setText("Capacity load failed: "+ex.getMessage());}}
 public void setHospitals(List<HospitalDiscovery.Hospital> list){var all=new LinkedHashMap<String,HospitalDiscovery.Hospital>();for(var h:hospitals.getItems())all.put(h.id(),h);for(var h:list)all.put(h.id(),h);hospitals.getItems().setAll(all.values());if(hospitals.getValue()==null)hospitals.getSelectionModel().selectFirst();}
 public boolean available(String id){return capacity(id).available();}
 public List<HospitalDiscovery.Hospital> hospitals(){return List.copyOf(hospitals.getItems());}
 public Capacity capacity(String id){return values.computeIfAbsent(id,k->DemoCapacity.seed(k));}
}
