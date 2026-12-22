package com.example.orm.repository;

import com.example.orm.entity.Module;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ModuleRepository extends JpaRepository<Module, Long> {

    List<Module> findByCourseIdOrderByOrderIndexAsc(Long courseId);

    @Query("""
            select distinct m from Module m
            left join fetch m.lessons
            where m.id = :id
            """)
    Optional<Module> findByIdWithLessons(@Param("id") Long id);
}