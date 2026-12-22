package com.example.orm.repository;

import com.example.orm.entity.QuizSubmission;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuizSubmissionRepository extends JpaRepository<QuizSubmission, Long> {

    @Query("""
            select qs from QuizSubmission qs
            join fetch qs.student
            join fetch qs.quiz
            where qs.quiz.id = :quizId
            """)
    List<QuizSubmission> findByQuizIdWithDetails(@Param("quizId") Long quizId);

    @Query("""
            select qs from QuizSubmission qs
            join fetch qs.quiz
            where qs.student.id = :studentId
            """)
    List<QuizSubmission> findByStudentIdWithQuiz(@Param("studentId") Long studentId);
}