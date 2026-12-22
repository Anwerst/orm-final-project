package com.example.orm.integrationtests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.orm.entity.Assignment;
import com.example.orm.entity.Category;
import com.example.orm.entity.Course;
import com.example.orm.entity.Module;
import com.example.orm.entity.QuestionType;
import com.example.orm.entity.Quiz;
import com.example.orm.entity.QuizSubmission;
import com.example.orm.entity.Role;
import com.example.orm.entity.Submission;
import com.example.orm.entity.SubmissionStatus;
import com.example.orm.entity.User;
import com.example.orm.exception.ConflictException;
import com.example.orm.exception.NotFoundException;
import com.example.orm.repository.CourseRepository;
import com.example.orm.repository.NotificationRepository;
import com.example.orm.repository.TagRepository;
import com.example.orm.service.AssignmentService;
import com.example.orm.service.CourseService;
import com.example.orm.service.EnrollmentService;
import com.example.orm.service.QuizService;
import com.example.orm.service.QuizService.OptionDraft;
import com.example.orm.service.QuizService.QuestionDraft;
import com.example.orm.service.UserService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.open-in-view=false"
})
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class LmsIntegrationTests {


    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private UserService userService;
    @Autowired
    private CourseService courseService;
    @Autowired
    private EnrollmentService enrollmentService;
    @Autowired
    private AssignmentService assignmentService;
    @Autowired
    private QuizService quizService;
    @Autowired
    private CourseRepository courseRepository;
    @Autowired
    private TagRepository tagRepository;
    @Autowired
    private NotificationRepository notificationRepository;

    private String uniq(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private Course createSampleCourse() {
        User teacher = userService.createUser("Teacher", uniq("t") + "@orm.local", Role.TEACHER, "bio", null, null);
        Category category = courseService.createCategory(uniq("Cat"));
        Course course = courseService.createCourse(
                "ORM Course", "Desc", 20, LocalDate.now(),
                category.getId(), teacher.getId(), Set.of(uniq("Tag"))
        );
        Module m1 = courseService.addModule(course.getId(), "M1", 1, "First");
        courseService.addModule(course.getId(), "M2", 2, "Second");
        courseService.addLesson(m1.getId(), "L1", "Content", null);
        return course;
    }

    @Test
    void lazyInitializationExceptionOccursOutsideTransactionAndJoinFetchFixesIt() {
        Course course = createSampleCourse();
        Course detached = courseRepository.findById(course.getId()).orElseThrow();
        assertThrows(LazyInitializationException.class, () -> detached.getModules().size());

        Course loaded = courseService.getCourseWithModules(course.getId());
        assertEquals(2, loaded.getModules().size());
        assertEquals(1, loaded.getModules().getFirst().getLessons().size());
    }

    @Test
    void courseCrudUpdateWorks() {
        Course course = createSampleCourse();
        Course updated = courseService.updateCourse(course.getId(), "Updated", "New desc", 30, LocalDate.now(), null);
        assertEquals("Updated", updated.getTitle());
        assertEquals(30, updated.getDurationHours());
    }

    @Test
    void deleteCourseCascadesModulesButKeepsTags() {
        Course course = createSampleCourse();
        String tagName = courseService.getCourseWithModules(course.getId()).getTags().iterator().next().getName();

        courseService.deleteCourse(course.getId());
        assertFalse(courseRepository.existsById(course.getId()));
        assertTrue(tagRepository.findByNameIgnoreCase(tagName).isPresent());
    }

    @Test
    void enrollAndUnenrollWorkflow() {
        Course course = createSampleCourse();
        User student = userService.createUser("Student", uniq("s") + "@orm.local", Role.STUDENT, null, null, null);

        enrollmentService.enrollStudent(course.getId(), student.getId());
        assertEquals(1, enrollmentService.getStudentsByCourse(course.getId()).size());
        assertEquals(1, enrollmentService.getCoursesByStudent(student.getId()).size());
        assertThrows(ConflictException.class, () -> enrollmentService.enrollStudent(course.getId(), student.getId()));

        enrollmentService.unenrollStudent(course.getId(), student.getId());
        assertTrue(enrollmentService.getStudentsByCourse(course.getId()).isEmpty());
    }

    @Test
    void assignmentSubmitAndGradeCreatesNotification() {
        Course course = createSampleCourse();
        Long lessonId = courseService.getCourseWithModules(course.getId()).getModules().getFirst().getLessons().getFirst().getId();
        User student = userService.createUser("Student", uniq("s") + "@orm.local", Role.STUDENT, null, null, null);

        Assignment hw = assignmentService.createAssignment(lessonId, "HW1", "Task", LocalDate.now().plusDays(3), 100);
        Submission sub = assignmentService.submitAssignment(hw.getId(), student.getId(), "solution");
        assertThrows(ConflictException.class, () -> assignmentService.submitAssignment(hw.getId(), student.getId(), "dup"));

        Submission graded = assignmentService.gradeSubmission(sub.getId(), 90, "Good");
        assertEquals(SubmissionStatus.GRADED, graded.getStatus());
        assertEquals(1, notificationRepository.findByRecipientIdOrderByCreatedAtDesc(student.getId()).size());
    }

    @Test
    void quizSingleChoiceScoringPasses() {
        Course course = createSampleCourse();
        Long moduleId = courseService.getCourseWithModules(course.getId()).getModules().getFirst().getId();
        User student = userService.createUser("Student", uniq("s") + "@orm.local", Role.STUDENT, null, null, null);

        Quiz quiz = quizService.createQuiz(
                moduleId, "Q1", 10,
                List.of(new QuestionDraft("2+2?", QuestionType.SINGLE_CHOICE,
                        List.of(new OptionDraft("4", true), new OptionDraft("5", false))))
        );
        Long qId = quiz.getQuestions().getFirst().getId();
        Long rightId = quiz.getQuestions().getFirst().getOptions().getFirst().getId();

        QuizSubmission result = quizService.takeQuiz(quiz.getId(), student.getId(), Map.of(qId, List.of(rightId)));
        assertEquals(100, result.getScore());
        assertTrue(result.isPassed());
    }

    @Test
    void quizMultipleChoiceRequiresExactOptionSet() {
        Course course = createSampleCourse();
        Long moduleId = courseService.getCourseWithModules(course.getId()).getModules().getLast().getId();
        User student = userService.createUser("Student", uniq("s") + "@orm.local", Role.STUDENT, null, null, null);

        Quiz quiz = quizService.createQuiz(
                moduleId, "Q2", 10,
                List.of(new QuestionDraft("Pick ORM frameworks", QuestionType.MULTIPLE_CHOICE,
                        List.of(new OptionDraft("Hibernate", true), new OptionDraft("EclipseLink", true), new OptionDraft("JUnit", false))))
        );
        Long qId = quiz.getQuestions().getFirst().getId();
        Long firstRight = quiz.getQuestions().getFirst().getOptions().getFirst().getId();

        QuizSubmission partial = quizService.takeQuiz(quiz.getId(), student.getId(), Map.of(qId, List.of(firstRight)));
        assertEquals(0, partial.getScore());
        assertFalse(partial.isPassed());
    }

    @Test
    void reviewCreationAndUniqueness() {
        Course course = createSampleCourse();
        User student = userService.createUser("Student", uniq("s") + "@orm.local", Role.STUDENT, null, null, null);

        courseService.addReview(course.getId(), student.getId(), 5, "Awesome");
        assertEquals(1, courseService.getReviewsByCourse(course.getId()).size());
        assertThrows(ConflictException.class,
                () -> courseService.addReview(course.getId(), student.getId(), 4, "Second"));
    }

    @Test
    void userProfileIsLoadedViaEntityGraph() {
        User created = userService.createUser("WithProfile", uniq("p") + "@orm.local", Role.STUDENT, "My bio", null, null);
        User loaded = userService.getById(created.getId());
        assertEquals("My bio", loaded.getProfile().getBio());
    }

    @Test
    void missingCourseThrowsNotFound() {
        assertThrows(NotFoundException.class, () -> courseService.getCourseWithModules(999_999L));
    }
}