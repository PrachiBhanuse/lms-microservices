package com.lms.course.config;

import com.lms.course.entity.CourseEntity;
import com.lms.course.repository.CourseRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CourseSeeder {

    @Bean
    CommandLineRunner seedCourses(CourseRepository repo) {
        return args -> {
            if (repo.count() == 0) {
                repo.save(course(
                        "Spring Boot Microservices Architecture",
                        "Learn how to design, secure, and deploy resilient microservices with Spring Boot 3 & Cloud Gateway.",
                        "Module 1: Service Boundaries & REST APIs\nModule 2: JWT & RBAC Security\nModule 3: API Gateway & Free Cloud Deployment",
                        "Backend Engineering",
                        "Lead Instructor",
                        "PUBLISHED"
                ));
                repo.save(course(
                        "React 18 Modern Frontend Patterns",
                        "Build responsive, role-aware enterprise portals using React, hooks, and clean state management.",
                        "Module 1: Component Composition\nModule 2: Auth & RBAC Guards\nModule 3: Admin Dashboards",
                        "Frontend Engineering",
                        "Lead Instructor",
                        "PUBLISHED"
                ));
                repo.save(course(
                        "Enterprise Security & API Token Governance",
                        "Best practices for user provisioning, role-based access control, and API token lifecycle management.",
                        "Module 1: Least Privilege RBAC\nModule 2: Token Hashing & Rotation\nModule 3: Audit Readiness",
                        "Security",
                        "System Administrator",
                        "DRAFT"
                ));
            }
        };
    }

    private CourseEntity course(String title, String desc, String content, String cat, String inst, String status) {
        CourseEntity c = new CourseEntity();
        c.setTitle(title);
        c.setDescription(desc);
        c.setContent(content);
        c.setCategory(cat);
        c.setInstructorName(inst);
        c.setStatus(status);
        c.setUpdatedBy("system-seed");
        return c;
    }
}
