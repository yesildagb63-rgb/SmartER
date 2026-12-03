import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.web.server.ResponseStatusException;
class StaffEnrollmentRulesTest {
    @Test void onlyStaffRoles(){for(String r:new String[]{"DOCTOR","NURSE","RECEPTIONIST"})assertEquals(r,StaffEnrollmentController.role(r));for(String r:new String[]{"ADMIN","doctor","",null})assertThrows(ResponseStatusException.class,()->StaffEnrollmentController.role(r));}
    @Test void tokenDigest(){assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",StaffEnrollmentController.digest("abc"));assertNotEquals(StaffEnrollmentController.digest("abc"),StaffEnrollmentController.digest("abd"));}
    @Test void fieldValidation(){assertEquals("demo",StaffEnrollmentController.field(" demo ",10));assertThrows(ResponseStatusException.class,()->StaffEnrollmentController.field(" ",10));assertThrows(ResponseStatusException.class,()->StaffEnrollmentController.field("long",2));}
}
