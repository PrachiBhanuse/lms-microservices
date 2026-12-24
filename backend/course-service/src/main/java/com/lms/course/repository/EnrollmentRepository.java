package com.lms.course.repository;

import com.lms.course.entity.EnrollmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<EnrollmentEntity, Long> {
    List<EnrollmentEntity> findByUserEmailIgnoreCase(String userEmail);
    Optional<EnrollmentEntity> findByCourseIdAndUserEmailIgnoreCase(Long courseId, String userEmail);
}
