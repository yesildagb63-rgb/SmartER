import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
/** Bundled reference catalog, independent of external services. */
public final class OfflineHospitalCatalog {
 public record Entry(String city,String district,HospitalDiscovery.Hospital hospital){}
 public static List<Entry> read() throws IOException {
  var in=OfflineHospitalCatalog.class.getResourceAsStream("/hospital-reference.tsv");
  if(in==null)throw new IOException("Missing bundled hospital catalog");
  var out=new ArrayList<Entry>();var ids=new HashSet<String>();
  try(var r=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8))){String line;while((line=r.readLine())!=null){if(line.isBlank()||line.startsWith("#"))continue;var a=line.split("\t",-1);if(a.length!=9)throw new IOException("Invalid catalog row");double lat=Double.parseDouble(a[4]),lon=Double.parseDouble(a[5]);if(!Double.isFinite(lat)||!Double.isFinite(lon)||Math.abs(lat)>90||Math.abs(lon)>180||!ids.add(a[2]))throw new IOException("Invalid catalog coordinates or ID");out.add(new Entry(a[0],a[1],new HospitalDiscovery.Hospital(a[2],a[3],lat,lon,a[6],a[7],a[8])));}}
  return List.copyOf(out);
 }
 public static List<HospitalDiscovery.Hospital> search(String city,String district)throws IOException{return read().stream().filter(e->HospitalCatalog.key(e.city()).equals(HospitalCatalog.key(city))&&(district.isBlank()||HospitalCatalog.key(e.district()).equals(HospitalCatalog.key(district)))).map(Entry::hospital).toList();}
 public static double metres(HospitalDiscovery.Hospital a,HospitalDiscovery.Hospital b){double p=Math.toRadians(a.lat()),q=Math.toRadians(b.lat()),d=q-p,l=Math.toRadians(b.lon()-a.lon());double h=Math.pow(Math.sin(d/2),2)+Math.cos(p)*Math.cos(q)*Math.pow(Math.sin(l/2),2);return 12742000*Math.asin(Math.sqrt(Math.max(0,Math.min(1,h))));}
}
