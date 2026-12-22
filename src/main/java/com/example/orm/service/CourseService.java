package com.example.orm.service;

import com.example.orm.entity.Category;
import com.example.orm.entity.Course;
import com.example.orm.entity.CourseReview;
import com.example.orm.entity.Lesson;
import com.example.orm.entity.Module;
import com.example.orm.entity.Role;
import com.example.orm.entity.Tag;
import com.example.orm.entity.User;
import com.example.orm.exception.BadRequestException;
import com.example.orm.exception.ConflictException;
import com.example.orm.exception.NotFoundException;
import com.example.orm.repository.CategoryRepository;
import com.example.orm.repository.CourseRepository;
import com.example.orm.repository.CourseReviewRepository;
import com.example.orm.repository.LessonRepository;
import com.example.orm.repository.ModuleRepository;
import com.example.orm.repository.TagRepository;
import com.example.orm.repository.UserRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CourseService {

    private final CourseRepository courseRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final TagRepository tagRepository;
    private final ModuleRepository moduleRepository;
    private final LessonRepository lessonRepository;
    private final CourseReviewRepository reviewRepository;

    public CourseService(CourseRepository courseRepository,
                         CategoryRepository categoryRepository,
                         UserRepository userRepository,
                         TagRepository tagRepository,
                         ModuleRepository moduleRepository,
                         LessonRepository lessonRepository,
                         CourseReviewRepository reviewRepository) {
        this.courseRepository = courseRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.tagRepository = tagRepository;
        this.moduleRepository = moduleRepository;
        this.lessonRepository = lessonRepository;
        this.reviewRepository = reviewRepository;
    }

    @Transactional
    public Category createCategory(String name) {
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Category already exists: " + name);
        }
        return categoryRepository.save(new Category(name));
    }

    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    @Transactional
    public Course createCourse(String title, String description, Integer durationHours,
                               LocalDate startDate, Long categoryId, Long teacherId, Set<String> tagNames) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new NotFoundException("Category not found: " + categoryId));
        User teacher = userRepository.findById(teacherId)
                .orElseThrow(() -> new NotFoundException("Teacher not found: " + teacherId));
        if (teacher.getRole() != Role.TEACHER && teacher.getRole() != Role.ADMIN) {
            throw new BadRequestException("User is not a teacher: " + teacherId);
        }

        Course course = new Course(title, description, durationHours, startDate, category, teacher);
        if (tagNames != null) {
            for (String rawName : tagNames) {
                String clean = rawName.trim();
                if (!clean.isEmpty()) {
                    Tag tag = tagRepository.findByNameIgnoreCase(clean)
                            .orElseGet(() -> tagRepository.save(new Tag(clean)));
                    course.getTags().add(tag);
                }
            }
        }
        return courseRepository.save(course);
    }

    public List<Course> getAllCourses() {
        return courseRepository.findAllWithSummary();
    }

    public Course getCourseWithModules(Long id) {
        Course course = courseRepository.findByIdWithModules(id)
                .orElseThrow(() -> new NotFoundException("Course not found: " + id));
        course.getTags().size();
        for (Module module : course.getModules()) {
            module.getLessons().size();
        }
        return course;
    }

    @Transactional
    public Course updateCourse(Long id, String title, String description, Integer durationHours,
                               LocalDate startDate, Long teacherId) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Course not found: " + id));
        course.setTitle(title);
        course.setDescription(description);
        course.setDurationHours(durationHours);
        course.setStartDate(startDate);
        if (teacherId != null) {
            User teacher = userRepository.findById(teacherId)
                    .orElseThrow(() -> new NotFoundException("Teacher not found: " + teacherId));
            if (teacher.getRole() != Role.TEACHER && teacher.getRole() != Role.ADMIN) {
                throw new BadRequestException("User is not a teacher: " + teacherId);
            }
            course.setTeacher(teacher);
        }
        return courseRepository.save(course);
    }

    @Transactional
    public void deleteCourse(Long id) {
        if (!courseRepository.existsById(id)) {
            throw new NotFoundException("Course not found: " + id);
        }
        courseRepository.deleteById(id);
    }

    @Transactional
    public Module addModule(Long courseId, String title, Integer orderIndex, String description) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new NotFoundException("Course not found: " + courseId));
        Module module = new Module(title, orderIndex, description);
        course.addModule(module);
        return moduleRepository.save(module);
    }

    @Transactional
    public Lesson addLesson(Long moduleId, String title, String content, String videoUrl) {
        Module module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new NotFoundException("Module not found: " + moduleId));
        Lesson lesson = new Lesson(title, content, videoUrl);
        module.addLesson(lesson);
        return lessonRepository.save(lesson);
    }

    @Transactional
    public CourseReview addReview(Long courseId, Long studentId, Integer rating, String comment) {
        if (reviewRepository.existsByStudentIdAndCourseId(studentId, courseId)) {
            throw new ConflictException("Student already reviewed this course");
        }
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new NotFoundException("Course not found: " + courseId));
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new NotFoundException("Student not found: " + studentId));
        return reviewRepository.save(new CourseReview(course, student, rating, comment));
    }

    public List<CourseReview> getReviewsByCourse(Long courseId) {
        return reviewRepository.findByCourseIdWithStudent(courseId);
    }
}