package com.example.orm.service;

import com.example.orm.entity.AnswerOption;
import com.example.orm.entity.Module;
import com.example.orm.entity.Question;
import com.example.orm.entity.QuestionType;
import com.example.orm.entity.Quiz;
import com.example.orm.entity.QuizSubmission;
import com.example.orm.entity.User;
import com.example.orm.exception.ConflictException;
import com.example.orm.exception.NotFoundException;
import com.example.orm.repository.ModuleRepository;
import com.example.orm.repository.QuizRepository;
import com.example.orm.repository.QuizSubmissionRepository;
import com.example.orm.repository.UserRepository;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class QuizService {

    public record OptionDraft(String text, boolean correct) {
    }

    public record QuestionDraft(String text, QuestionType type, List<OptionDraft> options) {
    }

    private final QuizRepository quizRepository;
    private final ModuleRepository moduleRepository;
    private final QuizSubmissionRepository quizSubmissionRepository;
    private final UserRepository userRepository;

    public QuizService(QuizRepository quizRepository,
                       ModuleRepository moduleRepository,
                       QuizSubmissionRepository quizSubmissionRepository,
                       UserRepository userRepository) {
        this.quizRepository = quizRepository;
        this.moduleRepository = moduleRepository;
        this.quizSubmissionRepository = quizSubmissionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Quiz createQuiz(Long moduleId, String title, Integer timeLimitMinutes, List<QuestionDraft> questions) {
        if (quizRepository.findByModuleId(moduleId).isPresent()) {
            throw new ConflictException("Module already has a quiz: " + moduleId);
        }
        Module module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new NotFoundException("Module not found: " + moduleId));
        Quiz quiz = new Quiz(title, timeLimitMinutes);
        if (questions != null) {
            for (QuestionDraft qd : questions) {
                Question question = new Question(qd.text(), qd.type());
                if (qd.options() != null) {
                    for (OptionDraft od : qd.options()) {
                        question.addOption(new AnswerOption(od.text(), od.correct()));
                    }
                }
                quiz.addQuestion(question);
            }
        }
        module.setQuiz(quiz);
        return quizRepository.save(quiz);
    }

    @Transactional
    public QuizSubmission takeQuiz(Long quizId, Long studentId, Map<Long, List<Long>> selectedAnswers) {
        Quiz quiz = quizRepository.findByIdWithQuestions(quizId)
                .orElseThrow(() -> new NotFoundException("Quiz not found: " + quizId));
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new NotFoundException("Student not found: " + studentId));

        List<Question> questions = quiz.getQuestions();
        int correctCount = 0;
        for (Question question : questions) {
            Set<Long> correctOptionIds = question.getOptions().stream()
                    .filter(AnswerOption::isCorrect)
                    .map(AnswerOption::getId)
                    .collect(Collectors.toSet());
            Set<Long> chosen = new HashSet<>(
                    selectedAnswers != null ? selectedAnswers.getOrDefault(question.getId(), List.of()) : List.of()
            );
            if (!correctOptionIds.isEmpty() && correctOptionIds.equals(chosen)) {
                correctCount++;
            }
        }

        int percent = questions.isEmpty() ? 0 : (int) Math.round((correctCount * 100.0) / questions.size());
        boolean passed = percent >= 70;
        return quizSubmissionRepository.save(new QuizSubmission(quiz, student, percent, passed));
    }

    public List<QuizSubmission> getResultsByQuiz(Long quizId) {
        return quizSubmissionRepository.findByQuizIdWithDetails(quizId);
    }

    public List<QuizSubmission> getResultsByStudent(Long studentId) {
        return quizSubmissionRepository.findByStudentIdWithQuiz(studentId);
    }
}
