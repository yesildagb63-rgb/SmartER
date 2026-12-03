import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import java.io.*;
import tools.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

public final class HospitalDiscovery {
 public record Hospital(String id,String name,double lat,double lon,String type,String address,String phone) {public String toString(){return name;}}
 public record Search(List<Hospital> hospitals,String source) {}
 @JsonIgnoreProperties(ignoreUnknown=true) public record Matrix(String code,Double[][] durations,Double[][] distances) {}
 @JsonIgnoreProperties(ignoreUnknown=true) public record Geometry(double[][] coordinates) {}
 @JsonIgnoreProperties(ignoreUnknown=true) public record Road(Geometry geometry,double distance,double duration) {}
 @JsonIgnoreProperties(ignoreUnknown=true) public record RoadResponse(String code,Road[] routes) {}
 private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).version(HttpClient.Version.HTTP_1_1).build();
 private final ObjectMapper json=new ObjectMapper();
 private final Path cache=Path.of(System.getProperty("user.home"),".smarter","hospital-cache");
 private static String enc(String s){return URLEncoder.encode(s,StandardCharsets.UTF_8);}
 private String request(HttpRequest req)throws Exception{var r=http.send(req,HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));if(r.statusCode()!=200)throw new IOException("External service HTTP "+r.statusCode());return r.body();}
 private static String areaName(String s){s=s.strip();if(!s.matches("[\\p{L} .'-]{1,70}"))throw new IllegalArgumentException("Use a valid city or district name");return s;}
 public Search search(String city,String district)throws Exception{return search(city,district,false);}
 public Search search(String city,String district,boolean refresh)throws Exception{
 city=areaName(city); district=district.strip(); if(!district.isEmpty())district=areaName(district);
 Files.createDirectories(cache); String key=Base64.getUrlEncoder().withoutPadding().encodeToString((city+"|"+district).getBytes(StandardCharsets.UTF_8)); Path file=cache.resolve(key+".xml");
 if(!refresh&&Files.exists(file)&&Files.getLastModifiedTime(file).toInstant().isAfter(Instant.now().minus(Duration.ofHours(24)))){var cached=parse(Files.readString(file));if(!cached.isEmpty())return new Search(cached,"Cached OSM data (<24h)");}
 String area="area[\"ISO3166-1\"=\"TR\"][admin_level=2]->.tr;area(area.tr)[boundary=administrative][admin_level=4][name=\""+city+"\"]->.province;";
 String region=district.isEmpty()?".province":".region";
 if(!district.isEmpty())area+="area(area.province)[boundary=administrative][name=\""+district+"\"]->.region;";
 String query="[out:json][timeout:25];"+area+"(nwr[amenity=hospital](area"+region+");nwr[healthcare=hospital](area"+region+"););out center;";
 List<String> queries=new ArrayList<>(); Exception last=null;
 boolean central=district.isEmpty() && HospitalCatalog.key(city).equals("istanbul");
 Path imported=cache.resolve("istanbul-central.json");
 if(central && !refresh && Files.exists(imported)){var list=parseJson(Files.readString(imported));if(!list.isEmpty())return new Search(list,"Imported OSM central Istanbul (partial coverage)");}
 if(central)queries.add("[out:json][timeout:25];nwr[\"amenity\"=\"hospital\"](41.00,28.85,41.15,29.05);out center;");
 // Resolve the region to a bounding box first, avoiding expensive nested area queries.
 try {
 String place=(district.isEmpty()?"":district+", ")+city+", Türkiye";
 String xml=request(HttpRequest.newBuilder(URI.create("https://nominatim.openstreetmap.org/search?format=xml&limit=1&countrycodes=tr&q="+enc(place))).header("User-Agent","SmartER-Educational/3.4.1").timeout(Duration.ofSeconds(15)).GET().build());
 var f=DocumentBuilderFactory.newInstance();f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
 var places=f.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))).getElementsByTagName("place");
 if(places.getLength()>0){String[] bb=((Element)places.item(0)).getAttribute("boundingbox").split(",");if(bb.length==4){String box=Double.parseDouble(bb[0])+","+Double.parseDouble(bb[2])+","+Double.parseDouble(bb[1])+","+Double.parseDouble(bb[3]);queries.add(boxQuery(box));}}
 }catch(Exception ex){if(ex instanceof InterruptedException)throw ex;last=ex;}
 // Known working central Istanbul query, explicitly partial coverage.
 if(district.isEmpty() && HospitalCatalog.key(city).equals("istanbul"))queries.add(boxQuery("41.00,28.85,41.15,29.05"));
 queries.add(query);
 for(String q:queries){for(String endpoint:List.of("https://overpass.kumi.systems/api/interpreter","https://overpass-api.de/api/interpreter")){
 try{String body=request(HttpRequest.newBuilder(URI.create(endpoint+"?data="+enc(q))).timeout(Duration.ofSeconds(32)).header("User-Agent","SmartER-Educational/3.4.1").header("Accept","application/json").GET().build());var list=parseResponse(body);if(!list.isEmpty())return new Search(list,q.equals(query)?"OSM administrative area":"OSM bounding box (partial coverage possible)");}catch(Exception ex){if(ex instanceof InterruptedException)throw ex;last=ex;System.err.println("Hospital discovery: "+endpoint+" : "+ex.getMessage());}
 }}
 if(central && Files.exists(imported)){var list=parseJson(Files.readString(imported));if(!list.isEmpty())return new Search(list,"Imported OSM central Istanbul (partial coverage; offline fallback)");}
 if(Files.exists(file)){var list=parse(Files.readString(file));if(!list.isEmpty())return new Search(list,"Offline cached OSM data; may be outdated");}if(last!=null)throw new IOException("Hospital source unavailable: "+last.getMessage(),last);return new Search(List.of(),"No OSM hospitals found; try province only");
 }
 private static String boxQuery(String box){return "[out:json][timeout:25];(nwr[amenity=hospital]("+box+");nwr[healthcare=hospital]("+box+"););out center;";}
 List<Hospital> parseResponse(String body)throws Exception{
 String clean=body.strip();if(clean.startsWith("\uFEFF"))clean=clean.substring(1).strip();
 if(clean.startsWith("{"))return parseJson(clean);
 if(clean.startsWith("<") && clean.matches("(?s).*<osm(?:\\s|>).*"))return parse(clean);
 throw new IOException("Unexpected external response format (not OSM JSON/XML)");
 }
 @SuppressWarnings("unchecked")
 List<Hospital> parseJson(String body)throws Exception{
 Map<String,Object> root=json.readValue(body,Map.class);
 if(root.containsKey("remark"))throw new IOException("Incomplete Overpass response: "+root.get("remark"));
 if(!(root.get("elements") instanceof List<?> elements))throw new IOException("Missing OSM elements");
 Map<String,Hospital> result=new LinkedHashMap<>();
 for(Object item:elements){if(!(item instanceof Map<?,?> e)||!(e.get("tags") instanceof Map<?,?> raw))continue;
 Map<String,Object> tags=(Map<String,Object>)raw;String name=tag(tags,"name:tr",tag(tags,"name",tag(tags,"official_name","")));if(name.isBlank())continue;
 Map<?,?> pos=e.get("center") instanceof Map<?,?> center?center:e;
 if(!(pos.get("lat") instanceof Number lat)||!(pos.get("lon") instanceof Number lon))continue;
 double y=lat.doubleValue(),x=lon.doubleValue();if(!Double.isFinite(y)||!Double.isFinite(x)||Math.abs(y)>90||Math.abs(x)>180)continue;
 String id=e.get("type")+"/"+e.get("id");if(!id.matches("(node|way|relation)/[0-9]+"))continue;
 result.put(id,new Hospital(id,name,y,x,tag(tags,"operator:type","unknown"),(tag(tags,"addr:street","")+" "+tag(tags,"addr:housenumber","")).strip(),tag(tags,"contact:phone",tag(tags,"phone",""))));}
 return result.values().stream().sorted(Comparator.comparing(Hospital::name)).toList();
 }
 private static String tag(Map<String,Object> tags,String key,String fallback){Object value=tags.get(key);return value instanceof String s&&!s.isBlank()?s:fallback;}
 static List<Hospital> parse(String xml)throws Exception{var f=DocumentBuilderFactory.newInstance();f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);f.setFeature("http://xml.org/sax/features/external-general-entities",false);f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);f.setExpandEntityReferences(false);var root=f.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))).getDocumentElement();if(root.getElementsByTagName("remark").getLength()>0)throw new IOException("Incomplete Overpass response");var result=new LinkedHashMap<String,Hospital>();for(Node n=root.getFirstChild();n!=null;n=n.getNextSibling()){if(!(n instanceof Element e)||!Set.of("node","way","relation").contains(e.getTagName()))continue;var tags=new HashMap<String,String>();var ts=e.getElementsByTagName("tag");for(int i=0;i<ts.getLength();i++){var t=(Element)ts.item(i);tags.put(t.getAttribute("k"),t.getAttribute("v"));}String name=tags.getOrDefault("name:tr",tags.get("name"));if(name==null||name.isBlank())name=tags.getOrDefault("official_name",tags.getOrDefault("operator","Unnamed OSM hospital"));Element pos=e;if(!e.hasAttribute("lat")){var centers=e.getElementsByTagName("center");if(centers.getLength()==0)continue;pos=(Element)centers.item(0);}double lat=Double.parseDouble(pos.getAttribute("lat")),lon=Double.parseDouble(pos.getAttribute("lon"));if(!Double.isFinite(lat)||!Double.isFinite(lon)||Math.abs(lat)>90||Math.abs(lon)>180)continue;String id=e.getTagName()+"/"+e.getAttribute("id");String type=tags.getOrDefault("operator:type","unknown");String addr=(tags.getOrDefault("addr:street","")+" "+tags.getOrDefault("addr:housenumber","")).strip();result.put(id,new Hospital(id,name,lat,lon,type,addr,tags.getOrDefault("contact:phone",tags.getOrDefault("phone",""))));}return result.values().stream().sorted(Comparator.comparing(Hospital::name)).toList();}
 private String coords(List<Hospital> hs){return String.join(";",hs.stream().map(h->h.lon()+","+h.lat()).toList());}
 private String get(String path)throws Exception{return request(HttpRequest.newBuilder(URI.create("https://router.project-osrm.org/"+path)).header("User-Agent","SmartER-Educational/3.3").timeout(Duration.ofSeconds(45)).GET().build());}
 public Matrix matrix(List<Hospital> hs)throws Exception{if(hs.size()<2||hs.size()>10)throw new IllegalArgumentException("Select 2–10 hospitals");var m=json.readValue(get("table/v1/driving/"+coords(hs)+"?annotations=duration,distance"),Matrix.class);if(!"Ok".equals(m.code())||m.durations()==null||m.distances()==null)throw new IOException("No road matrix");return m;}
 public Road route(List<Hospital> hs)throws Exception{var r=json.readValue(get("route/v1/driving/"+coords(hs)+"?overview=full&geometries=geojson&steps=false"),RoadResponse.class);if(!"Ok".equals(r.code())||r.routes()==null||r.routes().length==0)throw new IOException("No road route");return r.routes()[0];}
}
