package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.entity.Student;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.StudentMapper;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import az.iktex.organization.structure.testders.repository.StudentRepository;
import az.iktex.organization.structure.testders.request.StudentRequest;
import az.iktex.organization.structure.testders.response.StudentResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;
    @Mock
    private CourseRepository courseRepository;
    @Mock
    private StudentMapper studentMapper;
    @Mock
    private EnrollmentService enrollmentService;

    @InjectMocks
    private StudentService studentService;

    private final StudentRequest request = new StudentRequest("Ali", "Quliyev", 20);
    private final StudentResponse response = mock(StudentResponse.class);

    @Test
    void create_savesStudent() {
        Student student = new Student();
        when(studentMapper.toEntity(request)).thenReturn(student);
        when(studentRepository.save(student)).thenReturn(student);
        when(studentMapper.toResponse(student)).thenReturn(response);

        assertThat(studentService.create(request)).isSameAs(response);
    }

    @Test
    void getById_returnsStudentWithCourses() {
        Student student = new Student();
        when(studentRepository.findByIdWithCourses(3L)).thenReturn(Optional.of(student));
        when(studentMapper.toDetailResponse(student)).thenReturn(response);

        assertThat(studentService.getById(3L)).isSameAs(response);
    }

    @Test
    void getById_throwsWhenNotFound() {
        when(studentRepository.findByIdWithCourses(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.getById(3L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.STUDENT_NOT_FOUND);
    }

    @Test
    void getAll_returnsAllStudents() {
        List<Student> students = List.of(new Student());
        List<StudentResponse> responses = List.of(response);
        when(studentRepository.findAll()).thenReturn(students);
        when(studentMapper.toResponseList(students)).thenReturn(responses);

        assertThat(studentService.getAll()).isSameAs(responses);
    }

    @Test
    void getWithoutCourses_returnsStudentsWithoutCourses() {
        List<Student> students = List.of(new Student());
        List<StudentResponse> responses = List.of(response);
        when(studentRepository.findAllWithoutCourses()).thenReturn(students);
        when(studentMapper.toResponseList(students)).thenReturn(responses);

        assertThat(studentService.getWithoutCourses()).isSameAs(responses);
    }

    @Test
    void update_updatesStudent() {
        Student student = new Student();
        when(studentRepository.findById(3L)).thenReturn(Optional.of(student));
        when(studentMapper.toResponse(student)).thenReturn(response);

        assertThat(studentService.update(3L, request)).isSameAs(response);
        verify(studentMapper).updateEntity(request, student);
    }

    @Test
    void update_throwsWhenNotFound() {
        when(studentRepository.findById(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.update(3L, request))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.STUDENT_NOT_FOUND);
    }

    @Test
    void delete_deletesStudent() {
        Student student = new Student();
        when(studentRepository.findById(3L)).thenReturn(Optional.of(student));

        studentService.delete(3L);

        verify(studentRepository).delete(student);
    }

    @Test
    void enroll_reservesSeatAndAddsCourse() {
        Student student = new Student();
        Course course = new Course();
        when(studentRepository.findByIdWithCourses(3L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(studentRepository.existsByIdAndCoursesId(3L, 1L)).thenReturn(false);
        when(studentMapper.toDetailResponse(student)).thenReturn(response);

        assertThat(studentService.enroll(3L, 1L)).isSameAs(response);
        verify(enrollmentService).reserveSeat(1L);
        assertThat(student.getCourses()).containsExactly(course);
    }

    @Test
    void enroll_throwsWhenCourseNotFound() {
        when(studentRepository.findByIdWithCourses(3L)).thenReturn(Optional.of(new Student()));
        when(courseRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.enroll(3L, 1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.COURSE_NOT_FOUND);
    }

    @Test
    void enroll_throwsWhenAlreadyEnrolled() {
        when(studentRepository.findByIdWithCourses(3L)).thenReturn(Optional.of(new Student()));
        when(courseRepository.findById(1L)).thenReturn(Optional.of(new Course()));
        when(studentRepository.existsByIdAndCoursesId(3L, 1L)).thenReturn(true);

        assertThatThrownBy(() -> studentService.enroll(3L, 1L))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.STUDENT_ALREADY_ENROLLED);
        verify(enrollmentService, never()).reserveSeat(anyLong());
    }

    @Test
    void enroll_doesNotAddCourseWhenCourseFull() {
        Student student = new Student();
        BusinessException full = new BusinessException(ErrorCode.COURSE_FULL, 1L, 3);
        when(studentRepository.findByIdWithCourses(3L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(1L)).thenReturn(Optional.of(new Course()));
        when(studentRepository.existsByIdAndCoursesId(3L, 1L)).thenReturn(false);
        doThrow(full).when(enrollmentService).reserveSeat(1L);

        assertThatThrownBy(() -> studentService.enroll(3L, 1L)).isSameAs(full);
        assertThat(student.getCourses()).isEmpty();
    }

    @Test
    void unenroll_removesCourse() {
        Student student = new Student();
        Course course = new Course();
        student.addCourse(course);
        when(studentRepository.findByIdWithCourses(3L)).thenReturn(Optional.of(student));
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(studentRepository.existsByIdAndCoursesId(3L, 1L)).thenReturn(true);

        studentService.unenroll(3L, 1L);

        assertThat(student.getCourses()).isEmpty();
        assertThat(course.getStudents()).isEmpty();
    }

    @Test
    void unenroll_throwsWhenNotEnrolled() {
        when(studentRepository.findByIdWithCourses(3L)).thenReturn(Optional.of(new Student()));
        when(courseRepository.findById(1L)).thenReturn(Optional.of(new Course()));
        when(studentRepository.existsByIdAndCoursesId(3L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> studentService.unenroll(3L, 1L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.STUDENT_NOT_ENROLLED);
    }
}
