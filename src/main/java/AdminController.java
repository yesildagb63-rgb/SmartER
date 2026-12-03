import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService admin; private final UserRepository users; private final AuditRepository audit;
    public AdminController(AdminService admin,UserRepository users,AuditRepository audit) { this.admin=admin; this.users=users; this.audit=audit; }
    public record Create(String tcKimlikNo,String password,String fullName,UserRole role) {}
    public record Change(Boolean enabled,UserRole role,String password) {}
    private void page(int page,int size) { if(page<0||size<1||size>100) throw new IllegalArgumentException("Invalid page"); }
    @GetMapping("/staff") public Map<String,Object> staff(@RequestParam(name="page",defaultValue="0") int page,@RequestParam(name="size",defaultValue="50") int size) {
        page(page,size); return Map.of("users",users.findAll(page,size),"total",users.countUsers(),"active",users.countActiveUsers(),"doctors",users.countByRole(UserRole.DOCTOR),"nurses",users.countByRole(UserRole.NURSE),"reception",users.countByRole(UserRole.RECEPTIONIST));
    }
    @PostMapping("/staff") @ResponseStatus(HttpStatus.CREATED) public HospitalUser create(@AuthenticationPrincipal Jwt jwt,@RequestBody Create r) { return admin.create(Long.parseLong(jwt.getSubject()),r.tcKimlikNo(),r.password(),r.fullName(),r.role()); }
    @PostMapping("/staff/{id}/{action}") public Map<String,Boolean> change(@AuthenticationPrincipal Jwt jwt,@PathVariable("id") long id,@PathVariable("action") String action,@RequestBody Change r) { return admin.change(Long.parseLong(jwt.getSubject()),id,action,r.enabled(),r.role(),r.password()); }
    @GetMapping("/audit") public List<AuditRepository.Entry> audit(@RequestParam(name="page",defaultValue="0") int page,@RequestParam(name="size",defaultValue="50") int size) { page(page,size); return audit.list(page,size); }
    @ExceptionHandler(IllegalArgumentException.class) @ResponseStatus(HttpStatus.BAD_REQUEST) public Map<String,String> invalid() { return Map.of("error","Invalid staff request or duplicate identity"); }
}
