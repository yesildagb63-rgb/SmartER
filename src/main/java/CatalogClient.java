import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.nio.charset.StandardCharsets;
import tools.jackson.databind.ObjectMapper;
public final class CatalogClient {
 private static String enc(String s){return URLEncoder.encode(s,StandardCharsets.UTF_8);}
 public HospitalDiscovery.Search search(String city,String district,boolean refresh)throws Exception{
  String token=SessionManager.getToken();if(token==null)throw new IllegalStateException("Sign in again");
  String base=System.getProperty("smarter.api.url","http://127.0.0.1:8080/api");
  var req=HttpRequest.newBuilder(URI.create(base+"/admin/catalog?city="+enc(city)+"&district="+enc(district)+"&refresh="+refresh)).header("Authorization","Bearer "+token).timeout(Duration.ofSeconds(240)).GET().build();
  var r=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build().send(req,HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));if(r.statusCode()!=200)throw new java.io.IOException("Catalog HTTP "+r.statusCode()+switch(r.statusCode()){case 401 -> ": session expired or invalid"; case 403 -> ": access denied"; case 500 -> ": server/catalog database error; check Spring Boot terminal"; case 502 -> ": external hospital source unavailable; check Spring Boot terminal"; default -> ": check Spring Boot terminal";});return new ObjectMapper().readValue(r.body(),HospitalDiscovery.Search.class);
 }
}
