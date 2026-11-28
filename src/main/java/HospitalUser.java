
public class HospitalUser {

    private final long id;

    private final String fullName;

    private final UserRole role;

    private final boolean enabled;

    public HospitalUser(
        long id,
        String fullName,
        UserRole role,
        boolean enabled
    ) {

        this.id = id;
        this.fullName = fullName;
        this.role = role;
        this.enabled = enabled;
    }

    public long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public UserRole getRole() {
        return role;
    }

    public boolean isEnabled() {
        return enabled;
    }
}
