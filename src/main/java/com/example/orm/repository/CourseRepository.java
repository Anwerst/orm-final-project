package com.example.orm.repository;

import com.example.orm.entity.Course;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseRepository extends JpaRepository<Course, Long> {

    @Query("""
            select distinct c from Course c
            join fetch c.category
            join fetch c.teacher
            left join fetch c.tags
            """)
    List<Course> findAllWithSummary();

    @Query("""
            select distinct c from Course c
            join fetch c.category
            join fetch c.teacher
            left join fetch c.modules
            where c.id = :id
            """)
    Optional<Course> findByIdWithModules(@Param("id") Long id);

    List<Course> findByCategoryId(Long categoryId);
}