package com.smartcity.platform.controller;

import com.smartcity.platform.model.Complaint;
import com.smartcity.platform.model.Department;
import com.smartcity.platform.model.User;
import com.smartcity.platform.repository.CategoryRepository;
import com.smartcity.platform.repository.ComplaintRepository;
import com.smartcity.platform.repository.DepartmentRepository;
import com.smartcity.platform.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;


import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/complaints")
@CrossOrigin(origins = "*")
public class ComplaintController {


      
    @Autowired ComplaintRepository complaintRepository;
    @Autowired UserRepository userRepository;
    @Autowired DepartmentRepository departmentRepository;
    @Autowired CategoryRepository categoryRepository;

    private final String UPLOAD_DIR = "uploads/";

    // ============================================================
    // IMAGE SERVING
    // ============================================================
    @GetMapping("/images/{filename:.+}")
    public ResponseEntity<Resource> serveImage(@PathVariable String filename) {
        try {
            Path filePath = Paths.get(UPLOAD_DIR).resolve(filename).normalize();
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                return ResponseEntity.notFound().build();
            }
    
            String contentType;
            String lower = filename.toLowerCase();
            if (lower.endsWith(".mp4")) {
                contentType = "video/mp4";
            } else if (lower.endsWith(".webm")) {
                contentType = "video/webm";
            } else if (lower.endsWith(".mov")) {
                contentType = "video/quicktime";
            } else if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
                contentType = "image/jpeg";
            } else if (lower.endsWith(".png")) {
                contentType = "image/png";
            } else if (lower.endsWith(".gif")) {
                contentType = "image/gif";
            } else if (lower.endsWith(".webp")) {
                contentType = "image/webp";
            } else {
                contentType = Files.probeContentType(filePath);
                if (contentType == null) contentType = "application/octet-stream";
            }
    
            return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                .header("Cache-Control", "public, max-age=3600")
                .body(resource);
    
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
    // ============================================================
    // CITIZEN
    // ============================================================
    

    @PostMapping
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<?> createComplaint(
            @RequestParam("title") String title,
            @RequestParam("description") String description,
            @RequestParam("latitude") Double latitude,
            @RequestParam("longitude") Double longitude,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(value = "priority", defaultValue = "MEDIUM") String priority,
            @RequestParam(value = "video", required = false) MultipartFile video,

            @RequestParam(value = "image", required = false) MultipartFile image) throws IOException {

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email).orElseThrow();

        Complaint complaint = new Complaint();
        complaint.setTitle(title);
        complaint.setDescription(description);
        complaint.setLatitude(latitude);
        complaint.setLongitude(longitude);
        complaint.setCitizen(user);
        complaint.setStatus(Complaint.Status.PENDING);
        complaint.setPriority(Complaint.Priority.valueOf(priority.toUpperCase()));

        if (categoryId != null) {
            categoryRepository.findById(categoryId).ifPresent(complaint::setCategory);
        }

        if (image != null && !image.isEmpty()) {
            String fileName = UUID.randomUUID() + "_" + image.getOriginalFilename();
            Path path = Paths.get(UPLOAD_DIR + fileName);
            Files.createDirectories(path.getParent());
            Files.write(path, image.getBytes());
            complaint.setImageUrl("/api/complaints/images/" + fileName);
        }



        complaintRepository.save(complaint);
        return ResponseEntity.ok(Map.of(
            "message", "سکاڵاکەت بەسەرکەوتوویی نێردرا!",
            "id", complaint.getId()
        ));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<?> getMyComplaints(
            @RequestParam(value = "status", required = false) String status) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email).orElseThrow();
        return ResponseEntity.ok(filterByStatus(complaintRepository.findByCitizen(user), status));
    }

    // ============================================================
    // EMPLOYEE
    // ============================================================

    @GetMapping("/assigned")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public ResponseEntity<?> getAssignedComplaints(
            @RequestParam(value = "status", required = false) String status) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User employee = userRepository.findByEmail(email).orElseThrow();
        return ResponseEntity.ok(filterByStatus(complaintRepository.findByAssignedEmployee(employee), status));
    }

    // ============================================================
    // MANAGER / SUPER_ADMIN
    // ============================================================

    @GetMapping("/all")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<?> getAllComplaints(
            @RequestParam(value = "status", required = false) String status) {
        return ResponseEntity.ok(filterByStatus(complaintRepository.findAll(), status));
    }

    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<?> updateStatus(@PathVariable Long id, @RequestParam String status) {
        try {
            Complaint c = complaintRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("سکاڵا نەدۆزرایەوە"));
            c.setStatus(Complaint.Status.valueOf(status.toUpperCase()));
            complaintRepository.save(c);
            return ResponseEntity.ok(Map.of("message", "ستاتوس نوێکرایەوە بۆ: " + status));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", "ستاتوسی هەڵە: " + status));
        }
    }

    @PutMapping("/{id}/assign")
    @PreAuthorize("hasAnyRole('MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<?> assignComplaint(
            @PathVariable Long id,
            @RequestParam Long employeeId,
            @RequestParam(required = false) Long departmentId) {
        Complaint complaint = complaintRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("سکاڵا نەدۆزرایەوە"));
        User employee = userRepository.findById(employeeId)
            .orElseThrow(() -> new RuntimeException("کارمەند نەدۆزرایەوە"));

        complaint.setAssignedEmployee(employee);
        if (departmentId != null) {
            departmentRepository.findById(departmentId).ifPresent(complaint::setDepartment);
        }
        complaint.setStatus(Complaint.Status.IN_PROGRESS);
        complaintRepository.save(complaint);
        return ResponseEntity.ok(Map.of("message", "سکاڵا دیاری کرا بۆ: " + employee.getName()));
    }

    // ============================================================
    // STATISTICS
    // ============================================================

    @GetMapping("/stats")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getStats() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email).orElseThrow();

        List<Complaint> list;
        switch (user.getRole()) {
            case CITIZEN  -> list = complaintRepository.findByCitizen(user);
            case EMPLOYEE -> list = complaintRepository.findByAssignedEmployee(user);
            default       -> list = complaintRepository.findAll();
        }

        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("TOTAL",       (long) list.size());
        stats.put("PENDING",     list.stream().filter(c -> c.getStatus() == Complaint.Status.PENDING).count());
        stats.put("IN_PROGRESS", list.stream().filter(c -> c.getStatus() == Complaint.Status.IN_PROGRESS).count());
        stats.put("RESOLVED",    list.stream().filter(c -> c.getStatus() == Complaint.Status.RESOLVED).count());
        stats.put("REJECTED",    list.stream().filter(c -> c.getStatus() == Complaint.Status.REJECTED).count());
        return ResponseEntity.ok(stats);
    }

    // ============================================================
    // HELPERS FOR MANAGER
    // ============================================================

    @GetMapping("/employees")
    @PreAuthorize("hasAnyRole('MANAGER', 'SUPER_ADMIN')")
    public ResponseEntity<?> getEmployees() {
        return ResponseEntity.ok(
            userRepository.findAll().stream()
                .filter(u -> u.getRole().name().equals("EMPLOYEE"))
                .map(u -> Map.of("id", u.getId(), "name", u.getName(), "email", u.getEmail()))
                .collect(Collectors.toList())
        );
    }

    @GetMapping("/departments")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<?> getDepartments() {
        return ResponseEntity.ok(departmentRepository.findAll());
    }

    // ============================================================
    // PRIVATE HELPER
    // ============================================================

    private List<Complaint> filterByStatus(List<Complaint> list, String status) {
        if (status == null || status.isBlank() || status.equalsIgnoreCase("ALL")) return list;
        try {
            Complaint.Status s = Complaint.Status.valueOf(status.toUpperCase());
            return list.stream().filter(c -> c.getStatus() == s).collect(Collectors.toList());
        } catch (IllegalArgumentException e) {
            return list;
        }
    }
}