package com.lms.course.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "lms_enrollments", uniqueConstraints = @UniqueConstraint(columnNames = {"courseId", "userEmail"}))
public class EnrollmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long courseId;

    @Column(nullable = false)
    private String userEmail;

    private int progressPercent = 0;
    private String grade;

    @Column(nullable = false, updatable = false)
    private Instant enrolledAt;

    @PrePersist
    public void onCreate() {
        this.enrolledAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getCourseId() { return courseId; }
    public void setCourseId(Long courseId) { this.courseId = courseId; }
    public String getUserEmail() { return userEmail; }
    public void setUserEmail(String userEmail) { this.userEmail = userEmail; }
    public int getProgressPercent() { return progressPercent; }
    public void setProgressPercent(int progressPercent) { this.progressPercent = progressPercent; }
    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }
    public Instant getEnrolledAt() { return enrolledAt; }
}
