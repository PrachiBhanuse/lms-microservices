package com.lms.course.controller;

import com.lms.course.entity.CourseEntity;
import com.lms.course.entity.EnrollmentEntity;
import com.lms.course.repository.CourseRepository;
import com.lms.course.repository.EnrollmentRepository;
import com.lms.security.LmsPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/courses")
@Tag(name = "LMS Courses & Content", description = "Role-based LMS course viewing, editing, publishing, enrollment, and deletion")
public class CourseController {

    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;

    public CourseController(CourseRepository courseRepository, EnrollmentRepository enrollmentRepository) {
        this.courseRepository = courseRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    public record CourseRequest(
            @NotBlank String title,
            String description,
            String content,
            String category,
            String instructorName
    ) {}

    @GetMapping
    @PreAuthorize("hasAuthority('COURSE_READ')")
    @Operation(summary = "List or search courses")
    public List<CourseEntity> listCourses(@RequestParam(required = false) String query) {
        if (query != null && !query.isBlank()) {
            return courseRepository.findByTitleContainingIgnoreCaseOrCategoryContainingIgnoreCase(query, query);
        }
        return courseRepository.findAll();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('COURSE_READ')")
    @Operation(summary = "Get a single course")
    public CourseEntity getCourse(@PathVariable Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Course not found: " + id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('COURSE_CREATE')")
    @Operation(summary = "Create a new course (Admin, Editor, Instructor)")
    public CourseEntity createCourse(
            @Valid @RequestBody CourseRequest req,
            @AuthenticationPrincipal LmsPrincipal principal) {
        CourseEntity course = new CourseEntity();
        course.setTitle(req.title().trim());
        course.setDescription(req.description());
        course.setContent(req.content());
        course.setCategory(req.category() != null ? req.category() : "General");
        course.setInstructorName(req.instructorName() != null ? req.instructorName() :
                (principal != null ? principal.getFullName() : "Instructor"));
        course.setStatus("DRAFT");
        course.setUpdatedBy(principal != null ? principal.getEmail() : "system");
        return courseRepository.save(course);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('COURSE_EDIT')")
    @Operation(summary = "Edit course content (Admin, Editor, Instructor)")
    public CourseEntity updateCourse(
            @PathVariable Long id,
            @Valid @RequestBody CourseRequest req,
            @AuthenticationPrincipal LmsPrincipal principal) {
        CourseEntity course = getCourse(id);
        course.setTitle(req.title().trim());
        if (req.description() != null) course.setDescription(req.description());
        if (req.content() != null) course.setContent(req.content());
        if (req.category() != null) course.setCategory(req.category());
        if (req.instructorName() != null) course.setInstructorName(req.instructorName());
        course.setUpdatedBy(principal != null ? principal.getEmail() : "system");
        return courseRepository.save(course);
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('COURSE_PUBLISH')")
    @Operation(summary = "Publish a course (Admin, Moderator)")
    public CourseEntity publishCourse(@PathVariable Long id, @AuthenticationPrincipal LmsPrincipal principal) {
        CourseEntity course = getCourse(id);
        course.setStatus("PUBLISHED");
        course.setUpdatedBy(principal != null ? principal.getEmail() : "system");
        return courseRepository.save(course);
    }

    @PatchMapping("/{id}/archive")
    @PreAuthorize("hasAuthority('COURSE_MODERATE')")
    @Operation(summary = "Archive a course (Admin, Moderator)")
    public CourseEntity archiveCourse(@PathVariable Long id, @AuthenticationPrincipal LmsPrincipal principal) {
        CourseEntity course = getCourse(id);
        course.setStatus("ARCHIVED");
        course.setUpdatedBy(principal != null ? principal.getEmail() : "system");
        return courseRepository.save(course);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('COURSE_DELETE')")
    @Operation(summary = "Delete a course (Admin only)")
    public void deleteCourse(@PathVariable Long id) {
        CourseEntity course = getCourse(id);
        courseRepository.delete(course);
    }

    @PostMapping("/{id}/enroll")
    @PreAuthorize("hasAuthority('COURSE_ENROLL')")
    @Operation(summary = "Enroll in a published course (Learner, Admin)")
    public EnrollmentEntity enroll(@PathVariable Long id, @AuthenticationPrincipal LmsPrincipal principal) {
        CourseEntity course = getCourse(id);
        if (!"PUBLISHED".equalsIgnoreCase(course.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only PUBLISHED courses can be enrolled in");
        }
        String email = principal.getEmail();
        return enrollmentRepository.findByCourseIdAndUserEmailIgnoreCase(id, email)
                .orElseGet(() -> {
                    EnrollmentEntity e = new EnrollmentEntity();
                    e.setCourseId(id);
                    e.setUserEmail(email);
                    e.setProgressPercent(0);
                    return enrollmentRepository.save(e);
                });
    }

    @GetMapping("/enrollments")
    @PreAuthorize("hasAuthority('COURSE_READ')")
    @Operation(summary = "View enrollments (all for Admin/Instructor/Auditor, own for others)")
    public List<EnrollmentEntity> getEnrollments(@AuthenticationPrincipal LmsPrincipal principal) {
        if (principal.getPermissions().contains("LEARNER_GRADE")
                || principal.getPermissions().contains("AUDIT_READ")
                || "ADMIN".equals(principal.getRole())) {
            return enrollmentRepository.findAll();
        }
        return enrollmentRepository.findByUserEmailIgnoreCase(principal.getEmail());
    }

    @PatchMapping("/enrollments/{enrollmentId}/grade")
    @PreAuthorize("hasAuthority('LEARNER_GRADE')")
    @Operation(summary = "Grade or update learner progress (Instructor, Admin)")
    public EnrollmentEntity gradeEnrollment(
            @PathVariable Long enrollmentId,
            @RequestBody Map<String, Object> body) {
        EnrollmentEntity enrollment = enrollmentRepository.findById(enrollmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enrollment not found"));
        if (body.containsKey("progressPercent")) {
            enrollment.setProgressPercent(((Number) body.get("progressPercent")).intValue());
        }
        if (body.containsKey("grade")) {
            enrollment.setGrade((String) body.get("grade"));
        }
        return enrollmentRepository.save(enrollment);
    }
}
