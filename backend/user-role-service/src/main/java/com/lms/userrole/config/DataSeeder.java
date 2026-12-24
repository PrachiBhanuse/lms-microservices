package com.lms.userrole.config;

import com.lms.security.LmsRole;
import com.lms.userrole.entity.UserEntity;
import com.lms.userrole.entity.UserStatus;
import com.lms.userrole.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedUsers(UserRepository userRepository, PasswordEncoder encoder) {
        return args -> {
            seedIfMissing(userRepository, encoder, "System Administrator", "admin@lms.local", "Admin@123", LmsRole.ADMIN, "Platform Admin");
            seedIfMissing(userRepository, encoder, "Content Editor", "editor@lms.local", "Editor@123", LmsRole.EDITOR, "Curriculum");
            seedIfMissing(userRepository, encoder, "Read-Only Viewer", "viewer@lms.local", "Viewer@123", LmsRole.VIEWER, "Operations");
            seedIfMissing(userRepository, encoder, "Lead Instructor", "instructor@lms.local", "Instructor@123", LmsRole.INSTRUCTOR, "Engineering");
            seedIfMissing(userRepository, encoder, "Course Moderator", "moderator@lms.local", "Moderator@123", LmsRole.MODERATOR, "Quality");
            seedIfMissing(userRepository, encoder, "Student Learner", "learner@lms.local", "Learner@123", LmsRole.LEARNER, "Students");
            seedIfMissing(userRepository, encoder, "Compliance Auditor", "auditor@lms.local", "Auditor@123", LmsRole.AUDITOR, "Compliance");
        };
    }

    private void seedIfMissing(
            UserRepository repo,
            PasswordEncoder encoder,
            String name,
            String email,
            String rawPassword,
            LmsRole role,
            String department) {
        if (!repo.existsByEmailIgnoreCase(email)) {
            UserEntity user = new UserEntity();
            user.setFullName(name);
            user.setEmail(email);
            user.setPasswordHash(encoder.encode(rawPassword));
            user.setRole(role);
            user.setStatus(UserStatus.ACTIVE);
            user.setDepartment(department);
            user.setProvisionedBy("system-seed");
            repo.save(user);
        }
    }
}
