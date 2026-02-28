package com.smartcity.platform.service;

import com.smartcity.platform.model.Complaint;
import com.smartcity.platform.model.User;
import com.smartcity.platform.repository.ComplaintRepository;
import com.smartcity.platform.repository.DepartmentRepository;
import com.smartcity.platform.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service Layer بۆ بەڕێوەبردنی سکاڵاکان.
 * لۆجیکی کارەکان لێرە دایە — Controller تەنها داوا و وەڵام بەڕێوەدەبات.
 */
@Service
@Transactional
public class ComplaintService {

    @Autowired private ComplaintRepository complaintRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private DepartmentRepository departmentRepository;

    /**
     * سکاڵا پاشەکەوت بکە
     */
    public Complaint save(Complaint complaint) {
        return complaintRepository.save(complaint);
    }

    /**
     * سکاڵاکانی کاربەر بگره
     */
    @Transactional(readOnly = true)
    public List<Complaint> getByCitizen(User citizen, String statusFilter) {
        return filter(complaintRepository.findByCitizen(citizen), statusFilter);
    }

    /**
     * سکاڵاکانی دیاریکراو بۆ کارمەند
     */
    @Transactional(readOnly = true)
    public List<Complaint> getByEmployee(User employee, String statusFilter) {
        return filter(complaintRepository.findByAssignedEmployee(employee), statusFilter);
    }

    /**
     * هەموو سکاڵاکان
     */
    @Transactional(readOnly = true)
    public List<Complaint> getAll(String statusFilter) {
        return filter(complaintRepository.findAll(), statusFilter);
    }

    /**
     * ستاتوس نوێ بکەرەوە
     */
    public Complaint updateStatus(Long id, String status) {
        Complaint c = complaintRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("سکاڵا نەدۆزرایەوە: #" + id));
        c.setStatus(Complaint.Status.valueOf(status.toUpperCase()));
        return complaintRepository.save(c);
    }

    /**
     * کارمەند دیاری بکە بۆ سکاڵا
     */
    public Complaint assignToEmployee(Long complaintId, Long employeeId, Long departmentId) {
        Complaint c = complaintRepository.findById(complaintId)
            .orElseThrow(() -> new RuntimeException("سکاڵا نەدۆزرایەوە"));
        User emp = userRepository.findById(employeeId)
            .orElseThrow(() -> new RuntimeException("کارمەند نەدۆزرایەوە"));

        c.setAssignedEmployee(emp);
        c.setStatus(Complaint.Status.IN_PROGRESS);
        if (departmentId != null) {
            departmentRepository.findById(departmentId).ifPresent(c::setDepartment);
        }
        return complaintRepository.save(c);
    }

    /**
     * ئامار بگره بناو ڕۆڵی کاربەر
     */
    @Transactional(readOnly = true)
    public Map<String, Long> getStats(User user) {
        List<Complaint> list;
        switch (user.getRole()) {
            case CITIZEN  -> list = complaintRepository.findByCitizen(user);
            case EMPLOYEE -> list = complaintRepository.findByAssignedEmployee(user);
            default       -> list = complaintRepository.findAll();
        }

        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("TOTAL",       (long) list.size());
        stats.put("PENDING",     count(list, Complaint.Status.PENDING));
        stats.put("IN_PROGRESS", count(list, Complaint.Status.IN_PROGRESS));
        stats.put("RESOLVED",    count(list, Complaint.Status.RESOLVED));
        stats.put("REJECTED",    count(list, Complaint.Status.REJECTED));
        return stats;
    }

    // ---- helpers ----

    private List<Complaint> filter(List<Complaint> list, String status) {
        if (status == null || status.isBlank() || status.equalsIgnoreCase("ALL")) return list;
        try {
            Complaint.Status s = Complaint.Status.valueOf(status.toUpperCase());
            return list.stream().filter(c -> c.getStatus() == s).collect(Collectors.toList());
        } catch (IllegalArgumentException e) {
            return list;
        }
    }

    private long count(List<Complaint> list, Complaint.Status status) {
        return list.stream().filter(c -> c.getStatus() == status).count();
    }
}
