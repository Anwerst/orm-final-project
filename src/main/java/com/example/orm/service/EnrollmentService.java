package com.example.orm.service;

import com.example.orm.entity.Course;
import com.example.orm.entity.Enrollment;
import com.example.orm.entity.Role;
import com.example.orm.entity.User;
import com.example.orm.exception.BadRequestException;
import com.example.orm.exception.ConflictException;
import com.example.orm.exception.NotFoundException;
import com.example.orm.repository.CourseRepository;
import com.example.orm.repository.EnrollmentRepository;
import com.example.orm.repository.UserRepository;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;
    private final UserRepository userRepository;

    public EnrollmentService(EnrollmentRepository enrollmentRepository,
                             CourseRepository courseRepository,
                             UserRepository userRepository) {
        this.enrollmentRepository = enrollmentRepository;
        this.courseRepository = courseRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Enrollment enrollStudent(Long courseId, Long studentId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new NotFoundException("Course not found: " + courseId));
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new NotFoundException("User not found: " + studentId));
        if (student.getRole() != Role.STUDENT) {
            throw new BadRequestException("Only students can enroll in courses: " + studentId);
        }
        if (enrollmentRepository.existsByStudentIdAndCourseId(studentId, courseId)) {
            throw new ConflictException("Student is already enrolled in this course");
        }
        return enrollmentRepository.save(new Enrollment(student, course));
    }

    @Transactional
    public void unenrollStudent(Long courseId, Long studentId) {
        Enrollment enrollment = enrollmentRepository.findByStudentIdAndCourseId(studentId, courseId)
                .orElseThrow(() -> new NotFoundException("Enrollment not found"));
        enrollmentRepository.delete(enrollment);
    }

    public List<Enrollment> getStudentsByCourse(Long courseId) {
        return enrollmentRepository.findByCourseIdWithStudent(courseId);
    }

    public List<Enrollment> getCoursesByStudent(Long studentId) {
        return enrollmentRepository.findByStudentIdWithCourse(studentId);
    }
}