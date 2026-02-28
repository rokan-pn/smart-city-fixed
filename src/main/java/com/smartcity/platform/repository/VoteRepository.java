package com.smartcity.platform.repository;

import com.smartcity.platform.model.Complaint;
import com.smartcity.platform.model.User;
import com.smartcity.platform.model.Vote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface VoteRepository extends JpaRepository<Vote, Long> {
    long countByComplaint(Complaint complaint);
    boolean existsByComplaintAndUser(Complaint complaint, User user);
    Optional<Vote> findByComplaintAndUser(Complaint complaint, User user);
}
