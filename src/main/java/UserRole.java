
public enum UserRole {

    ADMIN,
    DOCTOR,
    NURSE,
    RECEPTIONIST;

    public String getDisplayName() {

        return switch (this) {

            case ADMIN -> "Administrator";

            case DOCTOR -> "Doctor";

            case NURSE -> "Nurse";

            case RECEPTIONIST -> "Receptionist";
        };
    }
}
