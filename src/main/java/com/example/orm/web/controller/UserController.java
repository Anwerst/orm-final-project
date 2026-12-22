package com.example.orm.web.controller;

import com.example.orm.entity.User;
import com.example.orm.service.AssignmentService;
import com.example.orm.service.EnrollmentService;
import com.example.orm.service.QuizService;
import com.example.orm.service.UserService;
import com.example.orm.web.dto.ApiDtos.CreateUserRequest;
import com.example.orm.web.dto.ApiDtos.EnrollmentResponse;
import com.example.orm.web.dto.ApiDtos.QuizResultResponse;
import com.example.orm.web.dto.ApiDtos.SubmissionResponse;
import com.example.orm.web.dto.ApiDtos.UserResponse;
import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final EnrollmentService enrollmentService;
    private final AssignmentService assignmentService;
    private final QuizService quizService;

    public UserController(UserService userService,
                          EnrollmentService enrollmentService,
                          AssignmentService assignmentService,
                          QuizService quizService) {
        this.userService = userService;
        this.enrollmentService = enrollmentService;
        this.assignmentService = assignmentService;
        this.quizService = quizService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request) {
        User user = userService.createUser(
                request.name(), request.email(), request.role(),
                request.bio(), request.avatarUrl(), request.phone()
        );
        return toResponse(user);
    }

    @GetMapping
    public List<UserResponse> getAll() {
        return userService.getAll().stream()
                .map(u -> new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole(), null))
                .toList();
    }

    @GetMapping("/{id}")
    public UserResponse getById(@PathVariable Long id) {
        return toResponse(userService.getById(id));
    }

    @GetMapping("/{id}/courses")
    public List<EnrollmentResponse> getCourses(@PathVariable Long id) {
        return enrollmentService.getCoursesByStudent(id).stream()
                .map(e -> new EnrollmentResponse(
                        e.getId(), id, null,
                        e.getCourse().getId(), e.getCourse().getTitle(),
                        e.getEnrolledAt(), e.getStatus().name()
                ))
                .toList();
    }

    @GetMapping("/{id}/submissions")
    public List<SubmissionResponse> getSubmissions(@PathVariable Long id) {
        return assignmentService.getSubmissionsByStudent(id).stream()
                .map(s -> new SubmissionResponse(
                        s.getId(), s.getAssignment().getId(), s.getAssignment().getTitle(),
                        id, null, s.getContent(), s.getScore(), s.getFeedback(),
                        s.getStatus().name(), s.getSubmittedAt()
                ))
                .toList();
    }

    @GetMapping("/{id}/quiz-results")
    public List<QuizResultResponse> getQuizResults(@PathVariable Long id) {
        return quizService.getResultsByStudent(id).stream()
                .map(r -> new QuizResultResponse(
                        r.getId(), r.getQuiz().getId(), r.getQuiz().getTitle(),
                        id, null, r.getScore(), r.isPassed(), r.getTakenAt()
                ))
                .toList();
    }

    private UserResponse toResponse(User user) {
        String bio = user.getProfile() != null ? user.getProfile().getBio() : null;
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(), bio);
    }
}