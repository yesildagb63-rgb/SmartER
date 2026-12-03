import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
@RestController
@RequestMapping("/api/admin/catalog")
public final class HospitalCatalogController {
 private final HospitalCatalog catalog=new HospitalCatalog();
 private final HospitalDiscovery discovery=new HospitalDiscovery();
 @GetMapping public HospitalDiscovery.Search search(@RequestParam("city") String city,@RequestParam("district") String district,@RequestParam(value="refresh",defaultValue="false") boolean refresh)throws Exception{
  if(!city.strip().matches("[\\p{L} .'-]{1,70}")||(!district.isBlank()&&!district.strip().matches("[\\p{L} .'-]{1,70}")))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid region");
  String key=HospitalCatalog.key(city)+"|"+HospitalCatalog.key(district);
  var bundled=OfflineHospitalCatalog.search(city,district);
  try {var old=catalog.load(key);var merged=new java.util.LinkedHashMap<String,HospitalDiscovery.Hospital>();for(var h:old)merged.put(h.id(),h);for(var h:bundled)merged.put(h.id(),h);var list=java.util.List.copyOf(merged.values());if(!bundled.isEmpty())catalog.save(key,list);return new HospitalDiscovery.Search(list,list.isEmpty()?"No local records for this region":"Local reference catalog / PostgreSQL; partial coverage; no live API");}
  catch(java.sql.SQLException e){System.err.println("Catalog database unavailable: "+e.getMessage());return new HospitalDiscovery.Search(bundled,"Bundled reference catalog; database unavailable; partial coverage");}
 }
}
