package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.InvalidRequestException;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.entity.Student;
import az.iktex.organization.structure.testders.mapper.CourseMapper;
import az.iktex.organization.structure.testders.mapper.StudentMapper;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import az.iktex.organization.structure.testders.repository.StudentRepository;
import az.iktex.organization.structure.testders.request.CourseRequest;
import az.iktex.organization.structure.testders.response.CourseResponse;
import az.iktex.organization.structure.testders.response.StudentResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CourseService {

    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;
    private final CourseMapper courseMapper;
    private final StudentMapper studentMapper;

    @Transactional(propagation = Propagation.REQUIRED)
    public CourseResponse create(CourseRequest request) {
        if (courseRepository.existsByTitle(request.title())) {
            throw new AlreadyExistsException(ErrorCode.COURSE_ALREADY_EXISTS, request.title());
        }
        Course course = courseMapper.toEntity(request);
        return courseMapper.toResponse(courseRepository.save(course));
    }

    public List<CourseResponse> getAll() {
        return courseMapper.toResponseList(courseRepository.findAll());
    }

    // findById: Hibernate əvvəlcə L2 cache-ə ("courses" region) baxır, varsa SELECT getmir.
    // JOIN FETCH olan JPQL sorğuları (məs. findByIdWithStudents) isə həmişə bazaya gedir.
    public CourseResponse getById(Long id) {
        return courseMapper.toResponse(findCourse(id));
    }

    public List<CourseResponse> getByStudent(Long studentId) {
        if (!studentRepository.existsById(studentId)) {
            throw new NotFoundException(ErrorCode.STUDENT_NOT_FOUND, studentId);
        }
        return courseMapper.toResponseList(courseRepository.findAllByStudentsId(studentId));
    }

    public List<StudentResponse> getStudents(Long courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw new NotFoundException(ErrorCode.COURSE_NOT_FOUND, courseId);
        }
        return studentMapper.toResponseList(studentRepository.findAllByCoursesId(courseId));
    }

    public long countStudents(Long courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw new NotFoundException(ErrorCode.COURSE_NOT_FOUND, courseId);
        }
        return courseRepository.countStudentsByCourseId(courseId);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public CourseResponse update(Long id, CourseRequest request) {
        Course course = findCourse(id);
        if (courseRepository.existsByTitleAndIdNot(request.title(), id)) {
            throw new AlreadyExistsException(ErrorCode.COURSE_TITLE_USED, request.title());
        }
        courseMapper.updateEntity(request, course);
        return courseMapper.toResponse(course);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void updateCapacity(Long id, Integer capacity) {
        if (capacity == null || capacity <= 0) {
            throw new InvalidRequestException(ErrorCode.COURSE_INVALID_CAPACITY, capacity);
        }
        if (courseRepository.updateCapacity(id, capacity) == 0) {
            throw new NotFoundException(ErrorCode.COURSE_NOT_FOUND, id);
        }
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void delete(Long id) {
        Course course = courseRepository.findByIdWithStudents(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.COURSE_NOT_FOUND, id));
        // Course inverse tərəfdir (mappedBy = "courses"): student_course cədvəlini yalnız Student idarə edir.
        // Kursu birbaşa silsək, Hibernate student_course sətirlərinə toxunmaz və
        // fk_sc_course xətası çıxar. Ona görə əvvəlcə hər tələbənin courses-undan bu kursu çıxarırıq,
        // Hibernate həmin sətirləri silir, sonra kursun özü silinir.
        for (Student student : new ArrayList<>(course.getStudents())) {
            student.removeCourse(course);
        }
        courseRepository.delete(course);
    }

    private Course findCourse(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.COURSE_NOT_FOUND, id));
    }
}
