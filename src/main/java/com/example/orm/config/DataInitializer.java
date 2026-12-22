package com.example.orm.config;

import com.example.orm.entity.Assignment;
import com.example.orm.entity.Category;
import com.example.orm.entity.Course;
import com.example.orm.entity.Lesson;
import com.example.orm.entity.Module;
import com.example.orm.entity.QuestionType;
import com.example.orm.entity.Quiz;
import com.example.orm.entity.Role;
import com.example.orm.entity.Submission;
import com.example.orm.entity.User;
import com.example.orm.repository.UserRepository;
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

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final UserService userService;
    private final CourseService courseService;
    private final EnrollmentService enrollmentService;
    private final AssignmentService assignmentService;
    private final QuizService quizService;

    public DataInitializer(UserRepository userRepository,
                           UserService userService,
                           CourseService courseService,
                           EnrollmentService enrollmentService,
                           AssignmentService assignmentService,
                           QuizService quizService) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
        this.assignmentService = assignmentService;
        this.quizService = quizService;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        User teacher = userService.createUser(
                "Alexey Alexeev", "teacher@orm.local", Role.TEACHER,
                "Senior Java engineer", null, "+7-900-000-00-01"
        );
        User student1 = userService.createUser(
                "Ivan Ivanov", "ivan@orm.local", Role.STUDENT,
                "Backend developer", null, null
        );
        User student2 = userService.createUser(
                "Maria Sokolova", "maria@orm.local", Role.STUDENT,
                "Java student", null, null
        );

        Category category = courseService.createCategory("ORM & Hibernate");
        Course course = courseService.createCourse(
                "Hibernate & JPA Mastery",
                "Entity mapping, lazy loading, JOIN FETCH and transactions",
                24, LocalDate.now(), category.getId(), teacher.getId(),
                Set.of("Java", "Hibernate", "PostgreSQL")
        );

        Module m1 = courseService.addModule(course.getId(), "Entity Lifecycle", 1, "Transient, Managed, Detached");
        Module m2 = courseService.addModule(course.getId(), "Fetching & N+1", 2, "LAZY, JOIN FETCH, EntityGraph");

        Lesson l1 = courseService.addLesson(m1.getId(), "Mapping basics", "Annotations @Entity and @Table", null);
        courseService.addLesson(m1.getId(), "Relations", "1-1, 1-M and M-M mappings", null);
        courseService.addLesson(m2.getId(), "LazyInitializationException", "Why sessions close early", null);
        courseService.addLesson(m2.getId(), "Solving N+1", "Using JOIN FETCH and @EntityGraph", null);

        enrollmentService.enrollStudent(course.getId(), student1.getId());
        enrollmentService.enrollStudent(course.getId(), student2.getId());

        Assignment hw1 = assignmentService.createAssignment(
                l1.getId(), "Design LMS schema", "Create 16 JPA entities with LAZY relations",
                LocalDate.now().plusDays(7), 100
        );
        Submission sub = assignmentService.submitAssignment(
                hw1.getId(), student1.getId(), "Submitted repository link"
        );
        assignmentService.gradeSubmission(sub.getId(), 95, "Clean mapping and unique constraints");

        Quiz quiz = quizService.createQuiz(
                m1.getId(), "Module 1 Quiz", 15,
                List.of(new QuestionDraft(
                        "Default fetch type for @OneToMany?",
                        QuestionType.SINGLE_CHOICE,
                        List.of(
                                new OptionDraft("LAZY", true),
                                new OptionDraft("EAGER", false)
                        )
                ))
        );
        Long correctOptionId = quiz.getQuestions().getFirst().getOptions().getFirst().getId();
        quizService.takeQuiz(
                quiz.getId(), student1.getId(),
                Map.of(quiz.getQuestions().getFirst().getId(), List.of(correctOptionId))
        );

        courseService.addReview(course.getId(), student1.getId(), 5, "Great practical examples");
    }
}