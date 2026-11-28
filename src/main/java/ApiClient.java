
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import tools.jackson.databind.ObjectMapper;

public class ApiClient {

    private final String baseUrl =
        System.getProperty(
            "smarter.api.url",
            "http://127.0.0.1:8080/api"
        );

    private final HttpClient client =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    private final ObjectMapper mapper =
        new ObjectMapper();

    public static class ConflictException
            extends RuntimeException {

        public ConflictException(String message) {
            super(message);
        }
    }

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

    private <T> T request(
        String method,
        String path,
        Object body,
        Class<T> type,
        boolean allowNotFound
    ) {

        try {

            HttpRequest.Builder builder =
                HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(10))
                    .header(
                        "Accept",
                        "application/json"
                    );

            if ("POST".equals(method)) {

                builder.header(
                    "Content-Type",
                    "application/json"
                );

                builder.POST(
                    body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(
                        mapper.writeValueAsString(body)
                    )
                );

            } else {

                builder.GET();
            }

            HttpResponse<String> response =
                client.send(
                    builder.build(),
                    HttpResponse.BodyHandlers.ofString()
                );

            int code = response.statusCode();

            if (code == 404 && allowNotFound) {
                return null;
            }

            if (code == 409) {

                throw new ConflictException(
                    "Patient queue changed. " +
                    "Review the updated queue."
                );
            }

            if (code == 400) {

                throw new IllegalArgumentException(
                    "Invalid request data."
                );
            }

            if (code < 200 || code >= 300) {

                throw new IllegalStateException(
                    "Server error: HTTP " + code
                );
            }

            return mapper.readValue(
                response.body(), type
            );

        } catch (InterruptedException ex) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                "Request interrupted.", ex
            );

        } catch (java.io.IOException ex) {

            throw new IllegalStateException(
                "Cannot connect to SmartER Server.",
                ex
            );
        }
    }

    public boolean isOnline() {

        try {

            Map<?, ?> response = request(
                "GET", "/health", null,
                Map.class, false
            );

            return "ONLINE".equals(
                response.get("status")
            );

        } catch (RuntimeException ex) {

            return false;
        }
    }

    public Patient registerPatient(
        String name, int age, int priority
    ) {

        if (name == null || name.isBlank()
            || name.trim().length() > 150
            || age < 0 || age > 120
            || priority < 1 || priority > 3) {

            throw new IllegalArgumentException(
                "Invalid patient data."
            );
        }

        return request(
            "POST",
            "/patients",
            Map.of(
                "name", name.trim(),
                "age", age,
                "priority", priority
            ),
            PatientData.class,
            false
        ).toPatient();
    }

    public Patient treatNextPatient() {

        Patient next = getNextPatient();

        if (next == null) {
            return null;
        }

        return treatNextPatient(next.getId());
    }

    public Patient treatNextPatient(
        int expectedPatientId
    ) {

        if (expectedPatientId <= 0) {

            throw new IllegalArgumentException(
                "Invalid patient ID."
            );
        }

        return request(
            "POST",
            "/patients/treat/" + expectedPatientId,
            null,
            PatientData.class,
            false
        ).toPatient();
    }

    public Patient getNextPatient() {

        PatientData data = request(
            "GET",
            "/patients/next",
            null,
            PatientData.class,
            true
        );

        return data == null
            ? null : data.toPatient();
    }

    public Patient searchPatientFast(int id) {

        PatientData data = request(
            "GET",
            "/patients/" + id,
            null,
            PatientData.class,
            true
        );

        return data == null
            ? null : data.toPatient();
    }

    private Patient[] convertPatients(
        PatientData[] data
    ) {

        Patient[] patients =
            new Patient[data.length];

        for (int i = 0; i < data.length; i++) {

            patients[i] = data[i].toPatient();
        }

        return patients;
    }

    private PatientPage convertPage(
        PatientPageData data
    ) {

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

    public PatientPage getWaitingPage(
        int page, int size
    ) {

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

    public PatientPage getCompletedPage(
        int page, int size
    ) {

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

        PagedSnapshotData data = request(
            "GET",
            "/snapshot/paged?waitingPage="
                + waitingPage
                + "&completedPage="
                + completedPage
                + "&size="
                + size,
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

    public Map<?, ?> getWebSocketStatistics() {

        return request(
            "GET",
            "/websocket/statistics",
            null,
            Map.class,
            false
        );
    }

    public Map<?, ?> getHashStatistics() {

        return request(
            "GET",
            "/hash/statistics",
            null,
            Map.class,
            false
        );
    }
}
