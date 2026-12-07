package com.izzdev.wedding;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "${app.frontend-origin:http://localhost:4200}")
public class RsvpController {
    private final RsvpRepository repository;

    @Value("${app.admin-token:}")
    private String adminToken;

    public RsvpController(RsvpRepository repository) {
        this.repository = repository;
    }

    @PostMapping("/rsvps")
    public RsvpResponse create(@Valid @RequestBody RsvpRequest request) {
        Rsvp saved = repository.save(new Rsvp(
                request.name().trim(), request.phone().trim(), request.attending(),
                request.pax(), request.message() == null ? "" : request.message().trim()));
        return new RsvpResponse(saved.getId(), "RSVP anda telah diterima.");
    }

    @GetMapping("/admin/rsvps")
    public List<Rsvp> list(
            @RequestHeader(value = "X-Admin-Token", required = false) String token,
            @RequestParam(required = false) Boolean attending) {
        requireAdmin(token);
        return attending == null
                ? repository.findAllByOrderByCreatedAtDesc()
                : repository.findAllByAttendingOrderByCreatedAtDesc(attending);
    }

    @GetMapping("/admin/stats")
    public Map<String, Long> stats(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requireAdmin(token);
        return Map.of(
                "total", repository.count(),
                "attending", repository.countByAttendingTrue(),
                "notAttending", repository.countByAttendingFalse(),
                "guests", repository.sumPaxByAttendingTrue());
    }

    @GetMapping("/wishes")
    public List<WishResponse> wishes() {
        return repository.findRecentWishes(PageRequest.of(0, 50)).stream()
                .map(rsvp -> new WishResponse(rsvp.getName(), rsvp.getMessage()))
                .toList();
    }

    @GetMapping(value = "/admin/rsvps.csv", produces = "text/csv")
    public ResponseEntity<byte[]> exportCsv(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requireAdmin(token);
        StringBuilder csv = new StringBuilder("id,nama,telefon,hadir,bilangan,ucapan,masa\r\n");
        for (Rsvp rsvp : repository.findAllByOrderByCreatedAtDesc()) {
            csv.append(rsvp.getId()).append(',')
                    .append(csv(rsvp.getName())).append(',')
                    .append(csv(rsvp.getPhone())).append(',')
                    .append(rsvp.isAttending() ? "Ya" : "Tidak").append(',')
                    .append(rsvp.getPax()).append(',')
                    .append(csv(rsvp.getMessage())).append(',')
                    .append(csv(String.valueOf(rsvp.getCreatedAt()))).append("\r\n");
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("rsvp.csv").build().toString())
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private String csv(String value) {
        String safe = value == null ? "" : value.replace("\"", "\"\"");
        if (!safe.isEmpty() && "=+-@\t\r".indexOf(safe.charAt(0)) >= 0) {
            safe = "'" + safe;
        }
        return "\"" + safe + "\"";
    }

    private void requireAdmin(String token) {
        if (adminToken == null || adminToken.isBlank() || token == null || !adminToken.equals(token)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Admin token required");
        }
    }

    public record RsvpRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 30) String phone,
            @NotNull Boolean attending,
            @NotNull @Min(1) @Max(10) Integer pax,
            @Size(max = 500) String message) {}

    public record RsvpResponse(Long id, String message) {}

    public record WishResponse(String name, String message) {}
}
