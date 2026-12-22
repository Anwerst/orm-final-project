package com.example.orm.repository;

import com.example.orm.entity.Enrollment;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    boolean existsByStudentIdAndCourseId(Long studentId, Long courseId);

    Optional<Enrollment> findByStudentIdAndCourseId(Long studentId, Long courseId);

    @Query("""
            select e from Enrollment e
            join fetch e.student
            where e.course.id = :courseId
            """)
    List<Enrollment> findByCourseIdWithStudent(@Param("courseId") Long courseId);

    @Query("""
            select e from Enrollment e
            join fetch e.course c
            join fetch c.category
            join fetch c.teacher
            where e.student.id = :studentId
            """)
    List<Enrollment> findByStudentIdWithCourse(@Param("studentId") Long studentId);
}