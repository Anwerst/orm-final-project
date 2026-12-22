package com.example.orm.unittests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.orm.entity.Assignment;
import com.example.orm.entity.Course;
import com.example.orm.entity.Lesson;
import com.example.orm.entity.Role;
import com.example.orm.entity.Submission;
import com.example.orm.entity.User;
import com.example.orm.exception.BadRequestException;
import com.example.orm.exception.ConflictException;
import com.example.orm.exception.NotFoundException;
import com.example.orm.repository.AssignmentRepository;
import com.example.orm.repository.CourseRepository;
import com.example.orm.repository.EnrollmentRepository;
import com.example.orm.repository.LessonRepository;
import com.example.orm.repository.NotificationRepository;
import com.example.orm.repository.SubmissionRepository;
import com.example.orm.repository.UserRepository;
import com.example.orm.service.AssignmentService;
import com.example.orm.service.EnrollmentService;
import com.example.orm.service.UserService;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class ServiceUnitTests {

    @Test
    void createUserRejectsDuplicateEmail() {
        UserRepository repo = mock(UserRepository.class);
        when(repo.existsByEmail("dup@orm.local")).thenReturn(true);
        UserService service = new UserService(repo);

        assertThrows(ConflictException.class,
                () -> service.createUser("Dup", "dup@orm.local", Role.STUDENT, null, null, null));
    }

    @Test
    void getUserThrowsWhenMissing() {
        UserRepository repo = mock(UserRepository.class);
        when(repo.findWithProfileById(99L)).thenReturn(Optional.empty());
        UserService service = new UserService(repo);

        assertThrows(NotFoundException.class, () -> service.getById(99L));
    }

    @Test
    void enrollRejectsTeacherRole() {
        CourseRepository courseRepo = mock(CourseRepository.class);
        UserRepository userRepo = mock(UserRepository.class);
        EnrollmentRepository enrollRepo = mock(EnrollmentRepository.class);
        when(courseRepo.findById(1L)).thenReturn(Optional.of(new Course()));
        when(userRepo.findById(2L)).thenReturn(Optional.of(new User("T", "t@orm.local", Role.TEACHER)));

        EnrollmentService service = new EnrollmentService(enrollRepo, courseRepo, userRepo);
        assertThrows(BadRequestException.class, () -> service.enrollStudent(1L, 2L));
    }

    @Test
    void enrollRejectsDuplicateEnrollment() {
        CourseRepository courseRepo = mock(CourseRepository.class);
        UserRepository userRepo = mock(UserRepository.class);
        EnrollmentRepository enrollRepo = mock(EnrollmentRepository.class);
        when(courseRepo.findById(1L)).thenReturn(Optional.of(new Course()));
        when(userRepo.findById(3L)).thenReturn(Optional.of(new User("S", "s@orm.local", Role.STUDENT)));
        when(enrollRepo.existsByStudentIdAndCourseId(3L, 1L)).thenReturn(true);

        EnrollmentService service = new EnrollmentService(enrollRepo, courseRepo, userRepo);
        assertThrows(ConflictException.class, () -> service.enrollStudent(1L, 3L));
    }

    @Test
    void submitRejectsDuplicateSubmission() {
        SubmissionRepository subRepo = mock(SubmissionRepository.class);
        when(subRepo.existsByStudentIdAndAssignmentId(3L, 10L)).thenReturn(true);

        AssignmentService service = new AssignmentService(
                mock(AssignmentRepository.class),
                mock(LessonRepository.class),
                subRepo,
                mock(UserRepository.class),
                mock(NotificationRepository.class)
        );
        assertThrows(ConflictException.class, () -> service.submitAssignment(10L, 3L, "work"));
    }

    @Test
    void gradeRejectsScoreAboveMaxScore() {
        Assignment hw = new Assignment("HW", "desc", LocalDate.now(), 50);
        hw.setLesson(new Lesson("L1", "c", null));
        Submission sub = new Submission(hw, new User("S", "s@orm.local", Role.STUDENT), "ans");
        SubmissionRepository subRepo = mock(SubmissionRepository.class);
        when(subRepo.findById(7L)).thenReturn(Optional.of(sub));

        AssignmentService service = new AssignmentService(
                mock(AssignmentRepository.class),
                mock(LessonRepository.class),
                subRepo,
                mock(UserRepository.class),
                mock(NotificationRepository.class)
        );
        BadRequestException ex = assertThrows(
                BadRequestException.class,
                () -> service.gradeSubmission(7L, 80, "too high")
        );
        assertEquals("Score must be between 0 and 50", ex.getMessage());
    }
}

