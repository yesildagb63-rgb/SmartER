import java.sql.*;
import java.util.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

@RestController
public class StaffEnrollmentController {
    private final IdentityService identity;
    private final PasswordService passwords;
    public StaffEnrollmentController(IdentityService identity, PasswordService passwords) throws SQLException {
        this.identity=identity; this.passwords=passwords;
        try(var c=DatabaseManager.getConnection();var s=c.createStatement()) {
            s.executeUpdate("""
                CREATE TABLE IF NOT EXISTS staff_enrollment (
                id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                tc_lookup VARCHAR(64) NOT NULL, full_name VARCHAR(150) NOT NULL,
                role VARCHAR(20) NOT NULL CHECK(role IN ('DOCTOR','NURSE','RECEPTIONIST')),
                hospital VARCHAR(150) NOT NULL, specialty VARCHAR(150) NOT NULL,
                personnel_code VARCHAR(80) NOT NULL, invite_hash VARCHAR(64) UNIQUE NOT NULL,
                expires_at TIMESTAMPTZ NOT NULL DEFAULT (CURRENT_TIMESTAMP + INTERVAL '24 hours'),
                state VARCHAR(20) NOT NULL DEFAULT 'INVITED' CHECK(state IN ('INVITED','PENDING','APPROVED','REJECTED')),
                password_hash VARCHAR(255), created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP)
                """);
            s.executeUpdate("CREATE UNIQUE INDEX IF NOT EXISTS staff_enrollment_open_identity ON staff_enrollment(tc_lookup) WHERE state IN ('INVITED','PENDING')");
        }
    }
    public record Invite(String tc,String name,String role,String hospital,String specialty,String code) {}
    public record Apply(String tc,String role,String token,String password) {}
    public record Entry(long id,String name,String role,String hospital,String specialty,String code,String state,String expires) {}
    static String digest(String token) { try {return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));} catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);} }
    static String role(String r) {if(!Set.of("DOCTOR","NURSE","RECEPTIONIST").contains(r==null?"":r))throw bad();return r;}
    static String field(String s,int max) {if(s==null||s.isBlank()||s.length()>max)throw bad();return s.trim();}
    static ResponseStatusException bad(){return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid enrollment data");}
    static ResponseStatusException conflict(){return new ResponseStatusException(HttpStatus.CONFLICT,"Enrollment unavailable");}
    private String lookup(String tc){if(tc==null||!TcKimlikValidator.isValid(tc))throw bad();return identity.protect(tc);}
    private static void audit(Connection c,Long actor,String action,long id)throws SQLException {
        try(var s=c.prepareStatement("INSERT INTO audit_logs(user_id,action,target_id,details,success) VALUES(?,?,?,?,true)")){s.setObject(1,actor,Types.BIGINT);s.setString(2,action);s.setLong(3,id);s.setString(4,"Demo staff enrollment");s.executeUpdate();}
    }
    private static void noAccount(Connection c,String tc)throws SQLException {try(var s=c.prepareStatement("SELECT 1 FROM hospital_users WHERE tc_lookup=?")){s.setString(1,tc);try(var r=s.executeQuery()){if(r.next())throw conflict();}}}
    @PostMapping("/api/admin/enrollment/invite")
    public Map<String,String> invite(@RequestBody Invite q,@AuthenticationPrincipal Jwt jwt)throws SQLException {
        String tc=lookup(q.tc()),r=role(q.role()),name=field(q.name(),150),h=field(q.hospital(),150),sp=field(q.specialty(),150),code=field(q.code(),80);
        byte[] bytes=new byte[24];new SecureRandom().nextBytes(bytes);String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        try(var c=DatabaseManager.getConnection()){c.setAutoCommit(false);noAccount(c,tc);
            try(var s=c.prepareStatement("INSERT INTO staff_enrollment(tc_lookup,full_name,role,hospital,specialty,personnel_code,invite_hash) VALUES(?,?,?,?,?,?,?) RETURNING id")){
                int i=0;for(String v:List.of(tc,name,r,h,sp,code,digest(token)))s.setString(++i,v);
                try(var rs=s.executeQuery()){rs.next();audit(c,Long.parseLong(jwt.getSubject()),"ENROLL_INVITE",rs.getLong(1));}}
            c.commit();return Map.of("token",token);
        }catch(SQLException e){if("23505".equals(e.getSQLState()))throw conflict();throw e;}
    }
    @PostMapping("/api/auth/enroll")
    public Map<String,String> apply(@RequestBody Apply q)throws SQLException {
        String tc=lookup(q.tc()),r=role(q.role()),token=field(q.token(),64);
        if(token.length()!=32)throw bad();
        try(var c=DatabaseManager.getConnection()){c.setAutoCommit(false);noAccount(c,tc);
            long id;try(var s=c.prepareStatement("SELECT id FROM staff_enrollment WHERE tc_lookup=? AND role=? AND invite_hash=? AND state='INVITED' AND expires_at>CURRENT_TIMESTAMP FOR UPDATE")){
                s.setString(1,tc);s.setString(2,r);s.setString(3,digest(token));try(var rs=s.executeQuery()){if(!rs.next())throw conflict();id=rs.getLong(1);}}
            String hash;try{hash=passwords.hash(q.password());}catch(IllegalArgumentException e){throw bad();}
            try(var s=c.prepareStatement("UPDATE staff_enrollment SET state='PENDING',password_hash=? WHERE id=?")){s.setString(1,hash);s.setLong(2,id);s.executeUpdate();}
            audit(c,null,"ENROLL_APPLY",id);c.commit();return Map.of("state","PENDING");
        }
    }
    @GetMapping("/api/admin/enrollment")
    public List<Entry> list(@RequestParam(defaultValue="0") int page)throws SQLException {
        if(page<0)throw bad();var out=new ArrayList<Entry>();try(var c=DatabaseManager.getConnection();var s=c.prepareStatement("SELECT id,full_name,role,hospital,specialty,personnel_code,state,expires_at FROM staff_enrollment ORDER BY CASE WHEN state='PENDING' THEN 0 ELSE 1 END,id DESC LIMIT 100 OFFSET ?")){s.setLong(1,(long)page*100);try(var r=s.executeQuery()){while(r.next())out.add(new Entry(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getString(5),r.getString(6),r.getString(7),r.getString(8)));}}return out;
    }
    @PostMapping("/api/admin/enrollment/{id}/{action}")
    public Map<String,String> decide(@PathVariable long id,@PathVariable String action,@AuthenticationPrincipal Jwt jwt)throws SQLException {
        if(!Set.of("approve","reject").contains(action))throw bad();boolean approve=action.equals("approve");
        try(var c=DatabaseManager.getConnection()){c.setAutoCommit(false);
            try(var s=c.prepareStatement("SELECT tc_lookup,full_name,role,password_hash,state FROM staff_enrollment WHERE id=? FOR UPDATE")){s.setLong(1,id);try(var r=s.executeQuery()){
                if(!r.next()||!(r.getString(5).equals("PENDING")||(!approve&&r.getString(5).equals("INVITED"))))throw conflict();
                if(approve){noAccount(c,r.getString(1));try(var ins=c.prepareStatement("INSERT INTO hospital_users(tc_lookup,full_name,role,password_hash,enabled) VALUES(?,?,?,?,true)")){for(int i=1;i<=4;i++)ins.setString(i,r.getString(i));ins.executeUpdate();}}
            }}
            String state=approve?"APPROVED":"REJECTED";try(var s=c.prepareStatement("UPDATE staff_enrollment SET state=?,password_hash=NULL WHERE id=?")){s.setString(1,state);s.setLong(2,id);s.executeUpdate();}
            audit(c,Long.parseLong(jwt.getSubject()),"ENROLL_"+state,id);c.commit();return Map.of("state",state);
        }catch(SQLException e){if("23505".equals(e.getSQLState()))throw conflict();throw e;}
    }
}
