package com.example.orm.web.controller;

import com.example.orm.entity.Assignment;
import com.example.orm.entity.Quiz;
import com.example.orm.entity.QuizSubmission;
import com.example.orm.entity.Submission;
import com.example.orm.service.AssignmentService;
import com.example.orm.service.QuizService;
import com.example.orm.service.QuizService.OptionDraft;
import com.example.orm.service.QuizService.QuestionDraft;
import com.example.orm.web.dto.ApiDtos.CreateAssignmentRequest;
import com.example.orm.web.dto.ApiDtos.CreateQuizRequest;
import com.example.orm.web.dto.ApiDtos.GradeSubmissionRequest;
import com.example.orm.web.dto.ApiDtos.QuizResultResponse;
import com.example.orm.web.dto.ApiDtos.SubmissionResponse;
import com.example.orm.web.dto.ApiDtos.SubmitAssignmentRequest;
import com.example.orm.web.dto.ApiDtos.TakeQuizRequest;
import jakarta.validation.Valid;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class LearningController {

    private final AssignmentService assignmentService;
    private final QuizService quizService;

    public LearningController(AssignmentService assignmentService, QuizService quizService) {
        this.assignmentService = assignmentService;
        this.quizService = quizService;
    }

    @PostMapping("/lessons/{lessonId}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createAssignment(@PathVariable Long lessonId,
                                                @Valid @RequestBody CreateAssignmentRequest request) {
        Assignment a = assignmentService.createAssignment(
                lessonId, request.title(), request.description(),
                request.dueDate(), request.maxScore()
        );
        return Map.of("id", a.getId(), "title", a.getTitle(), "maxScore", a.getMaxScore());
    }

    @PostMapping("/assignments/{assignmentId}/submit")
    @ResponseStatus(HttpStatus.CREATED)
    public SubmissionResponse submit(@PathVariable Long assignmentId,
                                     @Valid @RequestBody SubmitAssignmentRequest request) {
        Submission s = assignmentService.submitAssignment(
                assignmentId, request.studentId(), request.content()
        );
        return toSubmissionResponse(s);
    }

    @GetMapping("/assignments/{assignmentId}/submissions")
    public List<SubmissionResponse> getSubmissions(@PathVariable Long assignmentId) {
        return assignmentService.getSubmissionsByAssignment(assignmentId).stream()
                .map(this::toSubmissionResponse)
                .toList();
    }

    @PatchMapping("/submissions/{submissionId}/grade")
    public SubmissionResponse grade(@PathVariable Long submissionId,
                                    @Valid @RequestBody GradeSubmissionRequest request) {
        Submission s = assignmentService.gradeSubmission(
                submissionId, request.score(), request.feedback()
        );
        return toSubmissionResponse(s);
    }

    @PostMapping("/modules/{moduleId}/quiz")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> createQuiz(@PathVariable Long moduleId,
                                          @Valid @RequestBody CreateQuizRequest request) {
        List<QuestionDraft> drafts = request.questions().stream()
                .map(q -> new QuestionDraft(
                        q.text(), q.type(),
                        q.options().stream()
                                .map(o -> new OptionDraft(o.text(), o.correct()))
                                .toList()
                ))
                .toList();
        Quiz quiz = quizService.createQuiz(
                moduleId, request.title(), request.timeLimitMinutes(), drafts
        );
        return Map.of("id", quiz.getId(), "title", quiz.getTitle());
    }

    @PostMapping("/quizzes/{quizId}/take")
    @ResponseStatus(HttpStatus.CREATED)
    public QuizResultResponse takeQuiz(@PathVariable Long quizId,
                                       @Valid @RequestBody TakeQuizRequest request) {
        QuizSubmission r = quizService.takeQuiz(quizId, request.studentId(), request.answers());
        return new QuizResultResponse(
                r.getId(), r.getQuiz().getId(), r.getQuiz().getTitle(),
                r.getStudent().getId(), r.getStudent().getName(),
                r.getScore(), r.isPassed(), r.getTakenAt()
        );
    }

    @GetMapping("/quizzes/{quizId}/results")
    public List<QuizResultResponse> getQuizResults(@PathVariable Long quizId) {
        return quizService.getResultsByQuiz(quizId).stream()
                .map(r -> new QuizResultResponse(
                        r.getId(), r.getQuiz().getId(), r.getQuiz().getTitle(),
                        r.getStudent().getId(), r.getStudent().getName(),
                        r.getScore(), r.isPassed(), r.getTakenAt()
                ))
                .toList();
    }

    private SubmissionResponse toSubmissionResponse(Submission s) {
        return new SubmissionResponse(
                s.getId(), s.getAssignment().getId(), s.getAssignment().getTitle(),
                s.getStudent().getId(), s.getStudent().getName(),
                s.getContent(), s.getScore(), s.getFeedback(),
                s.getStatus().name(), s.getSubmittedAt()
        );
    }
}