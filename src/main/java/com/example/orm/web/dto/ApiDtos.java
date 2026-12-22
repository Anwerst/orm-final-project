package com.example.orm.web.dto;

import com.example.orm.entity.QuestionType;
import com.example.orm.entity.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ApiDtos {

    private ApiDtos() {
    }

    public record CreateUserRequest(
            @NotBlank String name,
            @NotBlank @Email String email,
            @NotNull Role role,
            String bio,
            String avatarUrl,
            String phone
    ) {
    }

    public record UserResponse(
            Long id,
            String name,
            String email,
            Role role,
            String bio
    ) {
    }

    public record CreateCategoryRequest(@NotBlank String name) {
    }

    public record CategoryResponse(Long id, String name) {
    }

    public record CreateCourseRequest(
            @NotBlank String title,
            String description,
            @Min(1) Integer durationHours,
            LocalDate startDate,
            @NotNull Long categoryId,
            @NotNull Long teacherId,
            Set<String> tags
    ) {
    }

    public record UpdateCourseRequest(
            @NotBlank String title,
            String description,
            @Min(1) Integer durationHours,
            LocalDate startDate,
            Long teacherId
    ) {
    }

    public record LessonResponse(Long id, String title, String content, String videoUrl) {
    }

    public record ModuleResponse(Long id, String title, Integer orderIndex, String description,
                                 List<LessonResponse> lessons) {
    }

    public record CourseSummaryResponse(Long id, String title, String category, String teacher,
                                        Integer durationHours, Set<String> tags) {
    }

    public record CourseDetailsResponse(Long id, String title, String description, String category,
                                        String teacher, Integer durationHours, LocalDate startDate,
                                        Set<String> tags, List<ModuleResponse> modules) {
    }

    public record CreateModuleRequest(
            @NotBlank String title,
            @NotNull @Min(1) Integer orderIndex,
            String description
    ) {
    }

    public record CreateLessonRequest(
            @NotBlank String title,
            String content,
            String videoUrl
    ) {
    }

    public record EnrollRequest(@NotNull Long studentId) {
    }

    public record EnrollmentResponse(Long id, Long studentId, String studentName,
                                     Long courseId, String courseTitle,
                                     LocalDate enrolledAt, String status) {
    }

    public record CreateAssignmentRequest(
            @NotBlank String title,
            String description,
            LocalDate dueDate,
            @Min(1) @Max(1000) Integer maxScore
    ) {
    }

    public record SubmitAssignmentRequest(
            @NotNull Long studentId,
            @NotBlank String content
    ) {
    }

    public record GradeSubmissionRequest(
            @NotNull @Min(0) Integer score,
            String feedback
    ) {
    }

    public record SubmissionResponse(Long id, Long assignmentId, String assignmentTitle,
                                     Long studentId, String studentName,
                                     String content, Integer score, String feedback,
                                     String status, LocalDateTime submittedAt) {
    }

    public record OptionRequest(@NotBlank String text, boolean correct) {
    }

    public record QuestionRequest(
            @NotBlank String text,
            @NotNull QuestionType type,
            @NotNull @Valid List<OptionRequest> options
    ) {
    }

    public record CreateQuizRequest(
            @NotBlank String title,
            @Min(1) Integer timeLimitMinutes,
            @NotNull @Valid List<QuestionRequest> questions
    ) {
    }

    public record TakeQuizRequest(
            @NotNull Long studentId,
            @NotNull Map<Long, List<Long>> answers
    ) {
    }

    public record QuizResultResponse(Long id, Long quizId, String quizTitle,
                                     Long studentId, String studentName,
                                     Integer score, boolean passed, LocalDateTime takenAt) {
    }

    public record CreateReviewRequest(
            @NotNull Long studentId,
            @NotNull @Min(1) @Max(5) Integer rating,
            String comment
    ) {
    }

    public record ReviewResponse(Long id, Long courseId, String studentName,
                                 Integer rating, String comment, LocalDateTime createdAt) {
    }
}