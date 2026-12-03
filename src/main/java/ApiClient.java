
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.io.IOException;
import java.util.Map;

import tools.jackson.databind.ObjectMapper;

public class ApiClient {

    private final String baseUrl = System.getProperty(
            "smarter.api.url",
            "http://127.0.0.1:8080/api"
    );

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private final ObjectMapper mapper = new ObjectMapper();

    // ================= SECURITY =================

    public static class AuthenticationException
            extends RuntimeException {

        public AuthenticationException(String message) {
            super(message);
        }
    }

    public static class AuthorizationException
            extends RuntimeException {

        public AuthorizationException(String message) {
            super(message);
        }
    }

    public static class ConflictException
            extends RuntimeException {

        public ConflictException(String message) {
            super(message);
        }
    }

    public record UserData(
            long id,
            String fullName,
            String role,
            boolean enabled
    ) {}

    public record LoginResponse(
            String token,
            String tokenType,
            long expiresIn,
            UserData user
    ) {}

    public UserData login(String tcKimlikNo, String password) {

        if (!TcKimlikValidator.isValid(tcKimlikNo)) {
            throw new IllegalArgumentException(
                    "Invalid T.C. Identity Number."
            );
        }

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                    "Password is required."
            );
        }

        SessionManager.logout();

        LoginResponse response = request(
                "POST",
                "/auth/login",
                Map.of(
                        "tcKimlikNo", tcKimlikNo,
                        "password", password
                ),
                LoginResponse.class,
                false
        );

        if (response == null
                || response.user() == null
                || !response.user().enabled()) {

            throw new AuthenticationException(
                    "Invalid login response."
            );
        }

        SessionManager.startSession(
                response.token(),
                response.user().id(),
                response.user().fullName(),
                response.user().role(),
                response.expiresIn()
        );

        return response.user();
    }

    public UserData getCurrentUser() {

        return request(
                "GET",
                "/auth/me",
                null,
                UserData.class,
                false
        );
    }

    public void logout() {
        SessionManager.logout();
    }

    // ================= DATA MODELS =================

    public record PatientData(
            int id,
            String name,
            int age,
            int priority,
            long arrivalOrder
    ) {

        public Patient toPatient() {
            return new Patient(
                    id, name, age, priority, arrivalOrder
            );
        }
    }

    public record Statistics(
            int total,
            int waiting,
            int critical,
            int completed
    ) {}

    public record SnapshotData(
            Statistics statistics,
            PatientData[] waiting,
            PatientData[] completed,
            PatientData[] heap
    ) {}

    public record HospitalSnapshot(
            Statistics statistics,
            Patient[] waiting,
            Patient[] completed,
            Patient[] heap
    ) {}

    public record PatientPageData(
            PatientData[] patients,
            int page,
            int size,
            int totalElements,
            int totalPages,
            boolean hasNext,
            boolean hasPrevious,
            long revision
    ) {}

    public record PatientPage(
            Patient[] patients,
            int page,
            int size,
            int totalElements,
            int totalPages,
            boolean hasNext,
            boolean hasPrevious,
            long revision
    ) {}

    public record PagedSnapshotData(
            Statistics statistics,
            PatientPageData waiting,
            PatientPageData completed,
            PatientData[] heap,
            PatientData nextPatient,
            long revision
    ) {}

    public record PagedHospitalSnapshot(
            Statistics statistics,
            PatientPage waiting,
            PatientPage completed,
            Patient[] heap,
            Patient nextPatient,
            long revision
    ) {}

    // ================= HTTP ENGINE =================

    private <T> T request(
            String method,
            String path,
            Object body,
            Class<T> responseType,
            boolean allowNotFound
    ) {

        boolean publicEndpoint =
                path.equals("/health")
                || path.equals("/auth/login") || path.equals("/auth/enroll");

        String token = null;

        if (!publicEndpoint) {

            token = SessionManager.getToken();

            if (token == null) {
                throw new AuthenticationException(
                        "Session expired. Please sign in."
                );
            }
        }

        try {

            HttpRequest.Builder builder =
                    HttpRequest.newBuilder()
                            .uri(URI.create(baseUrl + path))
                            .timeout(Duration.ofSeconds(10))
                            .header("Accept", "application/json");

            if (token != null) {

                builder.header(
                        "Authorization",
                        "Bearer " + token
                );
            }

            if ("POST".equals(method)) {

                builder.header(
                        "Content-Type",
                        "application/json"
                );

                if (body == null) {

                    builder.POST(
                            HttpRequest.BodyPublishers.noBody()
                    );

                } else {

                    builder.POST(
                            HttpRequest.BodyPublishers.ofString(
                                    mapper.writeValueAsString(body)
                            )
                    );
                }

            } else {
                builder.GET();
            }

            HttpResponse<String> response = client.send(
                    builder.build(),
                    HttpResponse.BodyHandlers.ofString()
            );

            int status = response.statusCode();

            if (status == 401) {

                if (!path.equals("/auth/login")) {
                    SessionManager.logout();
                }

                throw new AuthenticationException(
                        path.equals("/auth/login")
                                ? "Invalid identity number or password."
                                : "Session expired. Please sign in."
                );
            }

            if (status == 403) {

                throw new AuthorizationException(
                        "You do not have permission for this operation."
                );
            }

            if (status == 404 && allowNotFound) {
                return null;
            }

            if (status == 409) {

                throw new ConflictException(
                        "Patient queue changed. Review the updated queue."
                );
            }

            if (status == 400) {

                throw new IllegalArgumentException(
                        "Invalid request data."
                );
            }

            if (status == 429) {

                throw new IllegalStateException(
                        "Too many requests. Please try again later."
                );
            }

            if (status < 200 || status >= 300) {

                throw new IllegalStateException(
                        "Server error: HTTP " + status
                );
            }

            return mapper.readValue(
                    response.body(),
                    responseType
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Request interrupted.", e
            );

        } catch (IOException e) {

            throw new IllegalStateException(
                    "Unable to communicate with the server.", e
            );
        }
    }

    // ================= SERVER HEALTH =================

    public boolean isOnline() {

        try {

            Map<?, ?> response = request(
                    "GET",
                    "/health",
                    null,
                    Map.class,
                    false
            );

            return response != null
                    && "ONLINE".equals(response.get("status"));

        } catch (RuntimeException e) {
            return false;
        }
    }

    // ================= PATIENT OPERATIONS =================

    public Patient registerPatient(
            String name,
            int age,
            int priority
    ) {

        if (!SessionManager.canRegisterPatient()) {

            throw new AuthorizationException(
                    "Patient registration is not permitted."
            );
        }

        if (name == null
                || name.isBlank()
                || name.trim().length() > 150) {

            throw new IllegalArgumentException(
                    "Invalid patient name."
            );
        }

        if (age < 0 || age > 120) {

            throw new IllegalArgumentException(
                    "Age must be between 0 and 120."
            );
        }

        if (priority < 1 || priority > 3) {

            throw new IllegalArgumentException(
                    "Priority must be between 1 and 3."
            );
        }

        PatientData data = request(
                "POST",
                "/patients",
                Map.of(
                        "name", name.trim(),
                        "age", age,
                        "priority", priority
                ),
                PatientData.class,
                false
        );

        return data.toPatient();
    }

    public Patient treatNextPatient() {

        Patient next = getNextPatient();

        if (next == null) {
            return null;
        }

        return treatNextPatient(next.getId());
    }

    public Patient treatNextPatient(int expectedPatientId) {

        if (!SessionManager.canTreatPatient()) {

            throw new AuthorizationException(
                    "Patient treatment is not permitted."
            );
        }

        if (expectedPatientId <= 0) {

            throw new IllegalArgumentException(
                    "Invalid patient ID."
            );
        }

        PatientData data = request(
                "POST",
                "/patients/treat/" + expectedPatientId,
                null,
                PatientData.class,
                true
        );

        return data == null ? null : data.toPatient();
    }

    public Patient getNextPatient() {

        PatientData data = request(
                "GET",
                "/patients/next",
                null,
                PatientData.class,
                true
        );

        return data == null ? null : data.toPatient();
    }

    public Patient searchPatientFast(int id) {

        if (id <= 0) {
            throw new IllegalArgumentException(
                    "Invalid patient ID."
            );
        }

        PatientData data = request(
                "GET",
                "/patients/" + id,
                null,
                PatientData.class,
                true
        );

        return data == null ? null : data.toPatient();
    }

    // ================= DATA CONVERSION =================

    private Patient[] convertPatients(PatientData[] data) {

        if (data == null) {
            return new Patient[0];
        }

        Patient[] patients = new Patient[data.length];

        for (int i = 0; i < data.length; i++) {
            patients[i] = data[i].toPatient();
        }

        return patients;
    }

    private PatientPage convertPage(PatientPageData data) {

        return new PatientPage(
                convertPatients(data.patients()),
                data.page(),
                data.size(),
                data.totalElements(),
                data.totalPages(),
                data.hasNext(),
                data.hasPrevious(),
                data.revision()
        );
    }

    private Patient[] getPatients(String path) {

        PatientData[] data = request(
                "GET",
                path,
                null,
                PatientData[].class,
                false
        );

        return convertPatients(data);
    }

    // ================= PATIENT LISTS =================

    public Patient[] getWaitingPatients() {
        return getPatients("/patients/waiting");
    }

    public Patient[] getCompletedPatients() {
        return getPatients("/patients/completed");
    }

    public Patient[] getHeapSnapshot() {
        return getPatients("/heap");
    }

    public Statistics getStatistics() {

        return request(
                "GET",
                "/statistics",
                null,
                Statistics.class,
                false
        );
    }

    // ================= PAGINATION =================

    private void validatePage(int page, int size) {

        if (page < 0 || size < 1 || size > 100) {

            throw new IllegalArgumentException(
                    "Invalid pagination parameters."
            );
        }
    }

    public PatientPage getWaitingPage(int page, int size) {

        validatePage(page, size);

        PatientPageData data = request(
                "GET",
                "/patients/waiting/page?page="
                        + page + "&size=" + size,
                null,
                PatientPageData.class,
                false
        );

        return convertPage(data);
    }

    public PatientPage getCompletedPage(int page, int size) {

        validatePage(page, size);

        PatientPageData data = request(
                "GET",
                "/patients/completed/page?page="
                        + page + "&size=" + size,
                null,
                PatientPageData.class,
                false
        );

        return convertPage(data);
    }

    // ================= SNAPSHOTS =================

    public HospitalSnapshot getSnapshot() {

        SnapshotData data = request(
                "GET",
                "/snapshot",
                null,
                SnapshotData.class,
                false
        );

        return new HospitalSnapshot(
                data.statistics(),
                convertPatients(data.waiting()),
                convertPatients(data.completed()),
                convertPatients(data.heap())
        );
    }

    public PagedHospitalSnapshot getPagedSnapshot(
            int waitingPage,
            int completedPage,
            int size
    ) {

        validatePage(waitingPage, size);
        validatePage(completedPage, size);

        PagedSnapshotData data = request(
                "GET",
                "/snapshot/paged?waitingPage="
                        + waitingPage
                        + "&completedPage="
                        + completedPage
                        + "&size=" + size,
                null,
                PagedSnapshotData.class,
                false
        );

        return new PagedHospitalSnapshot(
                data.statistics(),
                convertPage(data.waiting()),
                convertPage(data.completed()),
                convertPatients(data.heap()),
                data.nextPatient() == null
                        ? null
                        : data.nextPatient().toPatient(),
                data.revision()
        );
    }

    // ================= SYSTEM ANALYTICS =================

    @SuppressWarnings("unchecked")
    public Map<String, Object> getWebSocketStatistics() {

        return request(
                "GET",
                "/websocket/statistics",
                null,
                Map.class,
                false
        );
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getHashStatistics() {

        return request(
                "GET",
                "/hash/statistics",
                null,
                Map.class,
                false
        );
    }
    public record Staff(long id,String fullName,String role,boolean enabled,String createdAt,String lastLogin) {}
    public record StaffPage(Staff[] users,long total,long active,long doctors,long nurses,long reception) {}
    public record AuditEntry(long id,Long userId,String action,Long targetId,String details,boolean success,String createdAt) {}
    public StaffPage staff(int page) { return request("GET","/admin/staff?page="+page+"&size=50",null,StaffPage.class,false); }
    public AuditEntry[] audit(int page) { return request("GET","/admin/audit?page="+page+"&size=50",null,AuditEntry[].class,false); }
    public void createStaff(String tc,String password,String name,String role) { request("POST","/admin/staff",Map.of("tcKimlikNo",tc,"password",password,"fullName",name,"role",role),UserData.class,false); }
    public void changeStaff(long id,String action,Map<String,Object> data) { request("POST","/admin/staff/"+id+"/"+action,data,Map.class,false); }
    public record Enrollment(long id,String name,String role,String hospital,String specialty,String code,String state,String expires) {}
    public String inviteStaff(Map<String,String> data){return (String)request("POST","/admin/enrollment/invite",data,Map.class,false).get("token");}
    public void enrollStaff(Map<String,String> data){request("POST","/auth/enroll",data,Map.class,false);}
    public Enrollment[] enrollments(int page){return request("GET","/admin/enrollment?page="+page,null,Enrollment[].class,false);}
    public void decideEnrollment(long id,String action){request("POST","/admin/enrollment/"+id+"/"+action,null,Map.class,false);}
}
