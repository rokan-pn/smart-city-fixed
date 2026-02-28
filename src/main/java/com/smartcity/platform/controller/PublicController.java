package com.smartcity.platform.controller;

import com.smartcity.platform.model.*;
import com.smartcity.platform.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/public")
@CrossOrigin(origins = "*")
public class PublicController {

    @Autowired private ComplaintRepository complaintRepository;
    @Autowired private VoteRepository voteRepository;
    @Autowired private CommentRepository commentRepository;
    @Autowired private UserRepository userRepository;

    // ============================================================
    // GET PUBLIC FEED - sorted by votes descending
    // ============================================================
    @GetMapping("/feed")
    public ResponseEntity<?> getFeed() {
        List<Complaint> all = complaintRepository.findAll();

        // Get current user if logged in (for hasVoted flag)
        User currentUser = getCurrentUser();

        List<Map<String, Object>> feed = all.stream().map(c -> {
            long votes = voteRepository.countByComplaint(c);
            boolean hasVoted = currentUser != null && voteRepository.existsByComplaintAndUser(c, currentUser);
            long commentCount = commentRepository.findByComplaintOrderByCreatedAtAsc(c).size();

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id",           c.getId());
            item.put("title",        c.getTitle());
            item.put("description",  c.getDescription());
            item.put("imageUrl",     c.getImageUrl());
            item.put("status",       c.getStatus());
            item.put("priority",     c.getPriority());
            item.put("latitude",     c.getLatitude());
            item.put("longitude",    c.getLongitude());
            item.put("createdAt",    c.getCreatedAt());
            item.put("votes",        votes);
            item.put("hasVoted",     hasVoted);
            item.put("commentCount", commentCount);
            if (c.getCitizen() != null) {
                item.put("citizenName", c.getCitizen().getName());
            }
            if (c.getDepartment() != null) {
                item.put("department", c.getDepartment().getName());
            }
            return item;
        })
        // Sort by votes descending, then by createdAt descending
        .sorted(Comparator
            .comparingLong((Map<String, Object> m) -> (Long) m.get("votes")).reversed()
            .thenComparing(m -> m.get("createdAt").toString(), Comparator.reverseOrder()))
        .collect(Collectors.toList());

        return ResponseEntity.ok(feed);
    }

    // ============================================================
    // VOTE on a complaint (toggle)
    // ============================================================
    @PostMapping("/vote/{complaintId}")
    public ResponseEntity<?> vote(@PathVariable Long complaintId) {
        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("message", "پێویستە بچۆیتە ژوورەوە"));
        }

        Complaint complaint = complaintRepository.findById(complaintId)
            .orElseThrow(() -> new RuntimeException("سکاڵا نەدۆزرایەوە"));

        Optional<Vote> existing = voteRepository.findByComplaintAndUser(complaint, user);
        if (existing.isPresent()) {
            // Remove vote (toggle off)
            voteRepository.delete(existing.get());
            long newCount = voteRepository.countByComplaint(complaint);
            return ResponseEntity.ok(Map.of(
                "message",  "دەنگەکەت لابرا",
                "voted",    false,
                "votes",    newCount
            ));
        } else {
            // Add vote
            Vote vote = new Vote();
            vote.setComplaint(complaint);
            vote.setUser(user);
            voteRepository.save(vote);
            long newCount = voteRepository.countByComplaint(complaint);
            return ResponseEntity.ok(Map.of(
                "message",  "دەنگت پێدرا",
                "voted",    true,
                "votes",    newCount
            ));
        }
    }

    // ============================================================
    // GET comments for a complaint
    // ============================================================
    @GetMapping("/comments/{complaintId}")
    public ResponseEntity<?> getComments(@PathVariable Long complaintId) {
        Complaint complaint = complaintRepository.findById(complaintId)
            .orElseThrow(() -> new RuntimeException("سکاڵا نەدۆزرایەوە"));

        List<Map<String, Object>> comments = commentRepository
            .findByComplaintOrderByCreatedAtAsc(complaint)
            .stream().map(c -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id",        c.getId());
                m.put("content",   c.getContent());
                m.put("createdAt", c.getCreatedAt());
                if (c.getUser() != null) {
                    m.put("userName", c.getUser().getName());
                    m.put("userRole", c.getUser().getRole());
                }
                return m;
            }).collect(Collectors.toList());

        return ResponseEntity.ok(comments);
    }

    // ============================================================
    // POST a comment (requires login)
    // ============================================================
    @PostMapping("/comments/{complaintId}")
    public ResponseEntity<?> addComment(
            @PathVariable Long complaintId,
            @RequestBody Map<String, String> body) {

        User user = getCurrentUser();
        if (user == null) {
            return ResponseEntity.status(401).body(Map.of("message", "پێویستە بچۆیتە ژوورەوە"));
        }

        String content = body.get("content");
        if (content == null || content.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "کۆمێنت بەتاڵ نابێت"));
        }

        Complaint complaint = complaintRepository.findById(complaintId)
            .orElseThrow(() -> new RuntimeException("سکاڵا نەدۆزرایەوە"));

        Comment comment = new Comment();
        comment.setContent(content.trim());
        comment.setComplaint(complaint);
        comment.setUser(user);
        commentRepository.save(comment);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id",        comment.getId());
        result.put("content",   comment.getContent());
        result.put("createdAt", comment.getCreatedAt());
        result.put("userName",  user.getName());
        result.put("userRole",  user.getRole());

        return ResponseEntity.ok(result);
    }

    // ============================================================
    // HELPER
    // ============================================================
    private User getCurrentUser() {
        try {
            String email = SecurityContextHolder.getContext().getAuthentication().getName();
            if (email == null || email.equals("anonymousUser")) return null;
            return userRepository.findByEmail(email).orElse(null);
        } catch (Exception e) {
            return null;
        }
    }
}
