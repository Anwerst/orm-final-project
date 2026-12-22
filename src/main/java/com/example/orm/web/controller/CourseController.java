package com.example.orm.web.controller;

import com.example.orm.entity.Category;
import com.example.orm.entity.Course;
import com.example.orm.entity.CourseReview;
import com.example.orm.entity.Enrollment;
import com.example.orm.entity.Lesson;
import com.example.orm.entity.Module;
import com.example.orm.entity.Tag;
import com.example.orm.service.CourseService;
import com.example.orm.service.EnrollmentService;
import com.example.orm.web.dto.ApiDtos.CategoryResponse;
import com.example.orm.web.dto.ApiDtos.CourseDetailsResponse;
import com.example.orm.web.dto.ApiDtos.CourseSummaryResponse;
import com.example.orm.web.dto.ApiDtos.CreateCategoryRequest;
import com.example.orm.web.dto.ApiDtos.CreateCourseRequest;
import com.example.orm.web.dto.ApiDtos.CreateLessonRequest;
import com.example.orm.web.dto.ApiDtos.CreateModuleRequest;
import com.example.orm.web.dto.ApiDtos.CreateReviewRequest;
import com.example.orm.web.dto.ApiDtos.EnrollRequest;
import com.example.orm.web.dto.ApiDtos.EnrollmentResponse;
import com.example.orm.web.dto.ApiDtos.LessonResponse;
import com.example.orm.web.dto.ApiDtos.ModuleResponse;
import com.example.orm.web.dto.ApiDtos.ReviewResponse;
import com.example.orm.web.dto.ApiDtos.UpdateCourseRequest;
import jakarta.validation.Valid;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class CourseController {

    private final CourseService courseService;
    private final EnrollmentService enrollmentService;

    public CourseController(CourseService courseService, EnrollmentService enrollmentService) {
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@Valid @RequestBody CreateCategoryRequest request) {
        Category category = courseService.createCategory(request.name());
        return new CategoryResponse(category.getId(), category.getName());
    }

    @GetMapping("/categories")
    public List<CategoryResponse> getCategories() {
        return courseService.getAllCategories().stream()
                .map(c -> new CategoryResponse(c.getId(), c.getName()))
                .toList();
    }

    @PostMapping("/courses")
    @ResponseStatus(HttpStatus.CREATED)
    public CourseDetailsResponse createCourse(@Valid @RequestBody CreateCourseRequest request) {
        Course created = courseService.createCourse(
                request.title(), request.description(), request.durationHours(),
                request.startDate(), request.categoryId(), request.teacherId(), request.tags()
        );
        return toDetails(courseService.getCourseWithModules(created.getId()));
    }

    @GetMapping("/courses")
    public List<CourseSummaryResponse> getCourses() {
        return courseService.getAllCourses().stream()
                .map(c -> new CourseSummaryResponse(
                        c.getId(), c.getTitle(), c.getCategory().getName(),
                        c.getTeacher().getName(), c.getDurationHours(),
                        c.getTags().stream().map(Tag::getName).collect(Collectors.toSet())
                ))
                .toList();
    }

    @GetMapping("/courses/{id}")
    public CourseDetailsResponse getCourse(@PathVariable Long id) {
        return toDetails(courseService.getCourseWithModules(id));
    }

    @PutMapping("/courses/{id}")
    public CourseDetailsResponse updateCourse(@PathVariable Long id,
                                              @Valid @RequestBody UpdateCourseRequest request) {
        courseService.updateCourse(
                id, request.title(), request.description(),
                request.durationHours(), request.startDate(), request.teacherId()
        );
        return toDetails(courseService.getCourseWithModules(id));
    }

    @DeleteMapping("/courses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCourse(@PathVariable Long id) {
        courseService.deleteCourse(id);
    }

    @PostMapping("/courses/{courseId}/modules")
    @ResponseStatus(HttpStatus.CREATED)
    public ModuleResponse addModule(@PathVariable Long courseId,
                                    @Valid @RequestBody CreateModuleRequest request) {
        Module module = courseService.addModule(
                courseId, request.title(), request.orderIndex(), request.description()
        );
        return new ModuleResponse(
                module.getId(), module.getTitle(), module.getOrderIndex(),
                module.getDescription(), List.of()
        );
    }

    @PostMapping("/modules/{moduleId}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    public LessonResponse addLesson(@PathVariable Long moduleId,
                                    @Valid @RequestBody CreateLessonRequest request) {
        Lesson lesson = courseService.addLesson(
                moduleId, request.title(), request.content(), request.videoUrl()
        );
        return new LessonResponse(
                lesson.getId(), lesson.getTitle(), lesson.getContent(), lesson.getVideoUrl()
        );
    }

    @PostMapping("/courses/{courseId}/enroll")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentResponse enroll(@PathVariable Long courseId,
                                     @Valid @RequestBody EnrollRequest request) {
        Enrollment e = enrollmentService.enrollStudent(courseId, request.studentId());
        return new EnrollmentResponse(
                e.getId(), e.getStudent().getId(), e.getStudent().getName(),
                e.getCourse().getId(), e.getCourse().getTitle(),
                e.getEnrolledAt(), e.getStatus().name()
        );
    }

    @DeleteMapping("/courses/{courseId}/enroll/{studentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unenroll(@PathVariable Long courseId, @PathVariable Long studentId) {
        enrollmentService.unenrollStudent(courseId, studentId);
    }

    @GetMapping("/courses/{courseId}/students")
    public List<EnrollmentResponse> getCourseStudents(@PathVariable Long courseId) {
        return enrollmentService.getStudentsByCourse(courseId).stream()
                .map(e -> new EnrollmentResponse(
                        e.getId(), e.getStudent().getId(), e.getStudent().getName(),
                        courseId, null, e.getEnrolledAt(), e.getStatus().name()
                ))
                .toList();
    }

    @PostMapping("/courses/{courseId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewResponse addReview(@PathVariable Long courseId,
                                    @Valid @RequestBody CreateReviewRequest request) {
        CourseReview review = courseService.addReview(
                courseId, request.studentId(), request.rating(), request.comment()
        );
        return new ReviewResponse(
                review.getId(), courseId, review.getStudent().getName(),
                review.getRating(), review.getComment(), review.getCreatedAt()
        );
    }

    @GetMapping("/courses/{courseId}/reviews")
    public List<ReviewResponse> getReviews(@PathVariable Long courseId) {
        return courseService.getReviewsByCourse(courseId).stream()
                .map(r -> new ReviewResponse(
                        r.getId(), courseId, r.getStudent().getName(),
                        r.getRating(), r.getComment(), r.getCreatedAt()
                ))
                .toList();
    }

    private CourseDetailsResponse toDetails(Course course) {
        Set<String> tags = course.getTags().stream().map(Tag::getName).collect(Collectors.toSet());
        List<ModuleResponse> modules = course.getModules().stream()
                .map(m -> new ModuleResponse(
                        m.getId(), m.getTitle(), m.getOrderIndex(), m.getDescription(),
                        m.getLessons().stream()
                                .map(l -> new LessonResponse(
                                        l.getId(), l.getTitle(), l.getContent(), l.getVideoUrl()
                                ))
                                .toList()
                ))
                .toList();
        return new CourseDetailsResponse(
                course.getId(), course.getTitle(), course.getDescription(),
                course.getCategory().getName(), course.getTeacher().getName(),
                course.getDurationHours(), course.getStartDate(), tags, modules
        );
    }
}
