package com.smartcity.platform.repository;

import com.smartcity.platform.model.Complaint;
import com.smartcity.platform.model.Department;
import com.smartcity.platform.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {
    List<Complaint> findByCitizen(User citizen);
    List<Complaint> findByDepartment(Department department);
    List<Complaint> findByAssignedEmployee(User employee);
}
