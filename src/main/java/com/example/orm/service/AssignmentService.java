package com.example.orm.service;

import com.example.orm.entity.Assignment;
import com.example.orm.entity.Lesson;
import com.example.orm.entity.Notification;
import com.example.orm.entity.Submission;
import com.example.orm.entity.SubmissionStatus;
import com.example.orm.entity.User;
import com.example.orm.exception.BadRequestException;
import com.example.orm.exception.ConflictException;
import com.example.orm.exception.NotFoundException;
import com.example.orm.repository.AssignmentRepository;
import com.example.orm.repository.LessonRepository;
import com.example.orm.repository.NotificationRepository;
import com.example.orm.repository.SubmissionRepository;
import com.example.orm.repository.UserRepository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AssignmentService {

    private final AssignmentRepository assignmentRepository;
    private final LessonRepository lessonRepository;
    private final SubmissionRepository submissionRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;

    public AssignmentService(AssignmentRepository assignmentRepository,
                             LessonRepository lessonRepository,
                             SubmissionRepository submissionRepository,
                             UserRepository userRepository,
                             NotificationRepository notificationRepository) {
        this.assignmentRepository = assignmentRepository;
        this.lessonRepository = lessonRepository;
        this.submissionRepository = submissionRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public Assignment createAssignment(Long lessonId, String title, String description,
                                       LocalDate dueDate, Integer maxScore) {
        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new NotFoundException("Lesson not found: " + lessonId));
        Assignment assignment = new Assignment(title, description, dueDate, maxScore);
        lesson.addAssignment(assignment);
        return assignmentRepository.save(assignment);
    }

    @Transactional
    public Submission submitAssignment(Long assignmentId, Long studentId, String content) {
        if (submissionRepository.existsByStudentIdAndAssignmentId(studentId, assignmentId)) {
            throw new ConflictException("Student already submitted this assignment");
        }
        Assignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new NotFoundException("Assignment not found: " + assignmentId));
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new NotFoundException("Student not found: " + studentId));
        return submissionRepository.save(new Submission(assignment, student, content));
    }

    @Transactional
    public Submission gradeSubmission(Long submissionId, Integer score, String feedback) {
        Submission submission = submissionRepository.findById(submissionId)
                .orElseThrow(() -> new NotFoundException("Submission not found: " + submissionId));
        int maxScore = submission.getAssignment().getMaxScore();
        if (score < 0 || score > maxScore) {
            throw new BadRequestException("Score must be between 0 and " + maxScore);
        }
        submission.setScore(score);
        submission.setFeedback(feedback);
        submission.setStatus(SubmissionStatus.GRADED);
        notificationRepository.save(new Notification(
                submission.getStudent(),
                "Graded assignment '" + submission.getAssignment().getTitle() + "': " + score + "/" + maxScore
        ));
        return submissionRepository.save(submission);
    }

    public List<Submission> getSubmissionsByAssignment(Long assignmentId) {
        return submissionRepository.findByAssignmentIdWithDetails(assignmentId);
    }

    public List<Submission> getSubmissionsByStudent(Long studentId) {
        return submissionRepository.findByStudentIdWithAssignment(studentId);
    }
}
