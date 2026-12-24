package com.lms.course.repository;

import com.lms.course.entity.CourseEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseRepository extends JpaRepository<CourseEntity, Long> {
    List<CourseEntity> findByTitleContainingIgnoreCaseOrCategoryContainingIgnoreCase(String title, String category);
}
