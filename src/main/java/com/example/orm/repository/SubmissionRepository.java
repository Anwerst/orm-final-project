package com.example.orm.repository;

import com.example.orm.entity.Submission;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    boolean existsByStudentIdAndAssignmentId(Long studentId, Long assignmentId);

    @Query("""
            select s from Submission s
            join fetch s.student
            join fetch s.assignment
            where s.assignment.id = :assignmentId
            """)
    List<Submission> findByAssignmentIdWithDetails(@Param("assignmentId") Long assignmentId);

    @Query("""
            select s from Submission s
            join fetch s.assignment
            where s.student.id = :studentId
            """)
    List<Submission> findByStudentIdWithAssignment(@Param("studentId") Long studentId);
}