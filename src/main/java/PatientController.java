
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class PatientController {

    private static final int DEFAULT_PAGE_SIZE = 50;
    private static final int MAX_PAGE_SIZE = 100;
    private static final int HEAP_LIMIT = 31;

    private final HospitalManager hospital;
    private final PatientEventHandler events;

    private final AuditRepository audit = new AuditRepository();
    private boolean admin() { var a=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication(); return a!=null && a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_ADMIN")); }
    private void record(String action, Patient patient) { var a=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication(); if(a!=null) { try { audit.log(Long.parseLong(a.getName()),action,(long)patient.getId(),"Patient operation",true); } catch(RuntimeException e) { System.err.println("Patient audit write failed"); } } }
    public PatientController(
        HospitalManager hospital,
        PatientEventHandler events
    ) {
        this.hospital = hospital;
        this.events = events;
    }

    public record PatientRequest(

        @NotBlank
        @Size(max = 150)
        String name,

        @NotNull
        @Min(0)
        @Max(120)
        Integer age,

        @NotNull
        @Min(1)
        @Max(3)
        Integer priority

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

    public record HospitalSnapshot(
        Map<String, Integer> statistics,
        Patient[] waiting,
        Patient[] completed,
        Patient[] heap
    ) {}

    public record PagedHospitalSnapshot(
        Map<String, Integer> statistics,
        PatientPage waiting,
        PatientPage completed,
        Patient[] heap,
        Patient nextPatient,
        long revision
    ) {}

    private int validatePagination(
        int page, int size
    ) {

        if (page < 0
            || size < 1
            || size > MAX_PAGE_SIZE) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid pagination parameters."
            );
        }

        long offset = (long) page * size;

        if (offset > Integer.MAX_VALUE) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Page offset is too large."
            );
        }

        return (int) offset;
    }

    private PatientPage createPage(
        Patient[] patients,
        int page,
        int size,
        int total
    ) {

        int totalPages = (int) (
            ((long) total + size - 1) / size
        );

        return new PatientPage(
            patients,
            page,
            size,
            total,
            totalPages,
            (long) page + 1 < totalPages,
            page > 0,
            hospital.getRevision()
        );
    }

    @GetMapping("/health")
    public Map<String, String> health() {

        return Map.of(
            "system", "SmartER",
            "status", "ONLINE",
            "version", "3.4.0"
        );
    }

    // Waiting patients with pagination.
    @GetMapping("/patients/waiting")
    public Patient[] getWaitingPatients(

        @RequestParam(
            name = "page",
            defaultValue = "0"
        )
        int page,

        @RequestParam(
            name = "size",
            defaultValue = "50"
        )
        int size

    ) {

        int offset =
            validatePagination(page, size);

        return hospital.getWaitingPatients(
            offset, size
        );
    }

    // Waiting patients with page metadata.
    @GetMapping("/patients/waiting/page")
    public PatientPage getWaitingPage(

        @RequestParam(
            name = "page",
            defaultValue = "0"
        )
        int page,

        @RequestParam(
            name = "size",
            defaultValue = "50"
        )
        int size

    ) {

        int offset =
            validatePagination(page, size);

        synchronized (hospital) {

            return createPage(
                hospital.getWaitingPatients(
                    offset, size
                ),
                page,
                size,
                hospital.getWaitingCount()
            );
        }
    }

    // Completed patients with pagination.
    @GetMapping("/patients/completed")
    public Patient[] getCompletedPatients(

        @RequestParam(
            name = "page",
            defaultValue = "0"
        )
        int page,

        @RequestParam(
            name = "size",
            defaultValue = "50"
        )
        int size

    ) {

        int offset =
            validatePagination(page, size);

        return hospital.getCompletedPatients(
            offset, size
        );
    }

    // Completed patients with page metadata.
    @GetMapping("/patients/completed/page")
    public PatientPage getCompletedPage(

        @RequestParam(
            name = "page",
            defaultValue = "0"
        )
        int page,

        @RequestParam(
            name = "size",
            defaultValue = "50"
        )
        int size

    ) {

        int offset =
            validatePagination(page, size);

        synchronized (hospital) {

            return createPage(
                hospital.getCompletedPatients(
                    offset, size
                ),
                page,
                size,
                hospital.getCompletedCount()
            );
        }
    }

    @GetMapping("/patients/next")
    public Patient getNextPatient() {

        Patient patient =
            hospital.getNextPatient();

        if (patient == null) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "No waiting patients."
            );
        }

        return patient;
    }

    // Custom Hash Table search.
    @GetMapping("/patients/{id}")
    public Patient searchPatient(
        @PathVariable("id") int id
    ) {

        Patient patient =
            hospital.searchPatientFast(id);

        if (patient == null) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Patient not found."
            );
        }

        return patient;
    }

    @PostMapping("/patients")
    @ResponseStatus(HttpStatus.CREATED)
    public Patient registerPatient(
        @Valid @RequestBody PatientRequest request
    ) {

        Patient patient =
            hospital.registerPatient(
                request.name(),
                request.age(),
                request.priority()
            );

        record("PATIENT_REGISTERED",patient);
        events.broadcastUpdate(
            "PATIENT_REGISTERED"
        );

        return patient;
    }

    // Legacy endpoint for existing clients.
    @PostMapping("/patients/treat")
    public Patient treatNextPatient() {

        Patient patient =
            hospital.treatNextPatient();

        if (patient == null) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "No waiting patients."
            );
        }

        events.broadcastUpdate(
            "PATIENT_COMPLETED"
        );

        return patient;
    }

    // Safe treatment with expected patient ID.
    @PostMapping("/patients/treat/{id}")
    public Patient treatExpectedPatient(
        @PathVariable("id") int id
    ) {

        try {

            Patient patient =
                hospital.treatNextPatient(id);

            if (patient == null) {

                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Patient queue changed."
                );
            }

            record("PATIENT_COMPLETED",patient);
            events.broadcastUpdate(
                "PATIENT_COMPLETED"
            );

            return patient;

        } catch (
            HospitalManager.PatientConflictException ex
        ) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                ex.getMessage()
            );
        }
    }

    @GetMapping("/statistics")
    public Map<String, Integer> statistics() {

        synchronized (hospital) {

            return Map.of(
                "total",
                hospital.getTotalCount(),

                "waiting",
                hospital.getWaitingCount(),

                "critical",
                hospital.getCriticalCount(),

                "completed",
                hospital.getCompletedCount()
            );
        }
    }

    // Limited heap visualization.
    @GetMapping("/heap")
    public Patient[] getHeap() {

        return hospital.getHeapSnapshot(
            HEAP_LIMIT
        );
    }

    // Backward-compatible limited snapshot.
    @GetMapping("/snapshot")
    public HospitalSnapshot snapshot() {

        synchronized (hospital) {

            return new HospitalSnapshot(

                statistics(),

                hospital.getTopWaitingPatients(
                    DEFAULT_PAGE_SIZE
                ),

                hospital.getCompletedPatients(
                    0, DEFAULT_PAGE_SIZE
                ),

                admin() ? hospital.getHeapSnapshot(HEAP_LIMIT) : new Patient[0]
            );
        }
    }

    // Consistent paginated dashboard snapshot.
    @GetMapping("/snapshot/paged")
    public PagedHospitalSnapshot pagedSnapshot(

        @RequestParam(
            name = "waitingPage",
            defaultValue = "0"
        )
        int waitingPage,

        @RequestParam(
            name = "completedPage",
            defaultValue = "0"
        )
        int completedPage,

        @RequestParam(
            name = "size",
            defaultValue = "50"
        )
        int size

    ) {

        int waitingOffset =
            validatePagination(
                waitingPage, size
            );

        int completedOffset =
            validatePagination(
                completedPage, size
            );

        synchronized (hospital) {

            PatientPage waiting =
                createPage(

                    hospital.getWaitingPatients(
                        waitingOffset, size
                    ),

                    waitingPage,
                    size,
                    hospital.getWaitingCount()
                );

            PatientPage completed =
                createPage(

                    hospital.getCompletedPatients(
                        completedOffset, size
                    ),

                    completedPage,
                    size,
                    hospital.getCompletedCount()
                );

            return new PagedHospitalSnapshot(

                statistics(),

                waiting,

                completed,

                admin() ? hospital.getHeapSnapshot(HEAP_LIMIT) : new Patient[0],

                hospital.getNextPatient(),

                hospital.getRevision()
            );
        }
    }

    @GetMapping("/revision")
    public Map<String, Long> revision() {

        return Map.of(
            "revision",
            hospital.getRevision()
        );
    }

    @GetMapping("/websocket/statistics")
    public Map<String, Object> websocketStatistics() {

        return Map.of(

            "connectedClients",
            events.getConnectedClients(),

            "totalEvents",
            events.getEventCount(),

            "protocol",
            "WebSocket",

            "endpoint",
            "/ws/patients"
        );
    }

    @GetMapping("/hash/statistics")
    public Map<String, Object> hashStatistics() {

        synchronized (hospital) {

            return Map.of(

                "capacity",
                hospital.getHashCapacity(),

                "loadFactor",
                hospital.getHashLoadFactor(),

                "collisions",
                hospital.getHashCollisionCount(),

                "resizes",
                hospital.getHashResizeCount(),

                "longestChain",
                hospital.getHashLongestChain()
            );
        }
    }
}
