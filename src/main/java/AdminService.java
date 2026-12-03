import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.Map;
@Service
public class AdminService {
    private final UserRepository users; private final AuthService auth; private final PasswordService passwords; private final AuditRepository audit;
    public AdminService(UserRepository users, AuthService auth, PasswordService passwords, AuditRepository audit) { this.users=users; this.auth=auth; this.passwords=passwords; this.audit=audit; }
    public HospitalUser create(long actor,String tc,String password,String name,UserRole role) {
        checkRole(role);
        var user=auth.createUser(tc,password,name,role);
        audit.log(actor,"USER_CREATED",user.getId(),"Staff account created",true); return user;
    }
    private void checkRole(UserRole role) { if(role==null || role==UserRole.ADMIN) throw new IllegalArgumentException("Invalid staff role"); }
    public Map<String,Boolean> change(long actor,long id,String action,Boolean enabled,UserRole role,String password) {
        if(actor==id) throw new IllegalArgumentException("Cannot modify own account");
        boolean ok=switch(action) {
            case "status" -> { if(enabled==null) throw new IllegalArgumentException("Status required"); yield users.setEnabled(id,enabled); }
            case "role" -> { checkRole(role); yield users.updateRole(id,role); }
            case "password" -> users.updatePassword(id,passwords.hash(password));
            default -> throw new IllegalArgumentException("Unknown operation");
        };
        audit.log(actor,"USER_"+action.toUpperCase(java.util.Locale.ROOT),id,"Staff account update",ok);
        if(!ok) throw new ResponseStatusException(HttpStatus.CONFLICT,"Account unavailable or protected");
        return Map.of("success",true);
    }
}
