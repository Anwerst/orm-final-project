package com.example.orm.repository;

import com.example.orm.entity.CourseReview;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {

    boolean existsByStudentIdAndCourseId(Long studentId, Long courseId);

    @Query("""
            select r from CourseReview r
            join fetch r.student
            where r.course.id = :courseId
            """)
    List<CourseReview> findByCourseIdWithStudent(@Param("courseId") Long courseId);
}