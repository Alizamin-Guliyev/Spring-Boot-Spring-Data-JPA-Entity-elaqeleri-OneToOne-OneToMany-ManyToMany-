package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.entity.Student;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.InvalidRequestException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.CourseMapper;
import az.iktex.organization.structure.testders.mapper.StudentMapper;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import az.iktex.organization.structure.testders.repository.StudentRepository;
import az.iktex.organization.structure.testders.request.CourseRequest;
import az.iktex.organization.structure.testders.response.CourseResponse;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock
    private CourseRepository courseRepository;
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private CourseMapper courseMapper;
    @Mock
    private StudentMapper studentMapper;

    @InjectMocks
    private CourseService courseService;

    private final CourseRequest request = new CourseRequest("Java", 5, "Əli Məmmədov");
    private final CourseResponse response = mock(CourseResponse.class);

    @Test
    void create_savesNewCourse() {
        Course course = new Course();
        when(courseRepository.existsByTitle("Java")).thenReturn(false);
        when(courseMapper.toEntity(request)).thenReturn(course);
        when(courseRepository.save(course)).thenReturn(course);
        when(courseMapper.toResponse(course)).thenReturn(response);

        assertThat(courseService.create(request)).isSameAs(response);
    }

    @Test
    void create_throwsWhenTitleExists() {
        when(courseRepository.existsByTitle("Java")).thenReturn(true);

        assertThatThrownBy(() -> courseService.create(request))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.COURSE_ALREADY_EXISTS);
        verify(courseRepository, never()).save(any());
    }

    @Test
    void getAll_returnsAllCourses() {
        List<Course> courses = List.of(new Course());
        List<CourseResponse> responses = List.of(response);
        when(courseRepository.findAll()).thenReturn(courses);
        when(courseMapper.toResponseList(courses)).thenReturn(responses);

        assertThat(courseService.getAll()).isSameAs(responses);
    }

    @Test
    void getById_returnsCourse() {
        Course course = new Course();
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(courseMapper.toResponse(course)).thenReturn(response);

        assertThat(courseService.getById(1L)).isSameAs(response);
    }

    @Test
    void getById_throwsWhenNotFound() {
        when(courseRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courseService.getById(1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.COURSE_NOT_FOUND);
    }

    @Test
    void getByStudent_returnsCoursesOfStudent() {
        List<Course> courses = List.of(new Course());
        List<CourseResponse> responses = List.of(response);
        when(studentRepository.existsById(3L)).thenReturn(true);
        when(courseRepository.findAllByStudentsId(3L)).thenReturn(courses);
        when(courseMapper.toResponseList(courses)).thenReturn(responses);

        assertThat(courseService.getByStudent(3L)).isSameAs(responses);
    }

    @Test
    void getByStudent_throwsWhenStudentNotFound() {
        when(studentRepository.existsById(3L)).thenReturn(false);

        assertThatThrownBy(() -> courseService.getByStudent(3L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.STUDENT_NOT_FOUND);
    }

    @Test
    void getStudents_returnsStudentsOfCourse() {
        List<Student> students = List.of(new Student());
        List<StudentResponse> responses = List.of(mock(StudentResponse.class));
        when(courseRepository.existsById(1L)).thenReturn(true);
        when(studentRepository.findAllByCoursesId(1L)).thenReturn(students);
        when(studentMapper.toResponseList(students)).thenReturn(responses);

        assertThat(courseService.getStudents(1L)).isSameAs(responses);
    }

    @Test
    void getStudents_throwsWhenCourseNotFound() {
        when(courseRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> courseService.getStudents(1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.COURSE_NOT_FOUND);
    }

    @Test
    void countStudents_returnsCount() {
        when(courseRepository.existsById(1L)).thenReturn(true);
        when(courseRepository.countStudentsByCourseId(1L)).thenReturn(7);

        assertThat(courseService.countStudents(1L)).isEqualTo(7L);
    }

    @Test
    void countStudents_throwsWhenCourseNotFound() {
        when(courseRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> courseService.countStudents(1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.COURSE_NOT_FOUND);
    }

    @Test
    void update_updatesCourse() {
        Course course = new Course();
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(courseRepository.existsByTitleAndIdNot("Java", 1L)).thenReturn(false);
        when(courseMapper.toResponse(course)).thenReturn(response);

        assertThat(courseService.update(1L, request)).isSameAs(response);
        verify(courseMapper).updateEntity(request, course);
    }

    @Test
    void update_throwsWhenTitleUsedByAnotherCourse() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(new Course()));
        when(courseRepository.existsByTitleAndIdNot("Java", 1L)).thenReturn(true);

        assertThatThrownBy(() -> courseService.update(1L, request))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.COURSE_TITLE_USED);
        verify(courseMapper, never()).updateEntity(any(), any());
    }

    @Test
    void updateCapacity_updatesCapacity() {
        when(courseRepository.updateCapacity(1L, 40)).thenReturn(1);

        courseService.updateCapacity(1L, 40);

        verify(courseRepository).updateCapacity(1L, 40);
    }

    @Test
    void updateCapacity_throwsWhenCapacityNull() {
        assertThatThrownBy(() -> courseService.updateCapacity(1L, null))
                .isInstanceOf(InvalidRequestException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.COURSE_INVALID_CAPACITY);
        verify(courseRepository, never()).updateCapacity(anyLong(), anyInt());
    }

    @Test
    void updateCapacity_throwsWhenCapacityNotPositive() {
        assertThatThrownBy(() -> courseService.updateCapacity(1L, 0))
                .isInstanceOf(InvalidRequestException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.COURSE_INVALID_CAPACITY);
        verify(courseRepository, never()).updateCapacity(anyLong(), anyInt());
    }

    @Test
    void updateCapacity_throwsWhenCourseNotFound() {
        when(courseRepository.updateCapacity(1L, 40)).thenReturn(0);

        assertThatThrownBy(() -> courseService.updateCapacity(1L, 40))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.COURSE_NOT_FOUND);
    }

    @Test
    void delete_removesCourseFromStudentsThenDeletes() {
        Course course = new Course();
        Student first = new Student();
        Student second = new Student();
        first.addCourse(course);
        second.addCourse(course);
        when(courseRepository.findByIdWithStudents(1L)).thenReturn(Optional.of(course));

        courseService.delete(1L);

        assertThat(course.getStudents()).isEmpty();
        assertThat(first.getCourses()).isEmpty();
        assertThat(second.getCourses()).isEmpty();
        verify(courseRepository).delete(course);
    }

    @Test
    void delete_throwsWhenNotFound() {
        when(courseRepository.findByIdWithStudents(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> courseService.delete(1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.COURSE_NOT_FOUND);
        verify(courseRepository, never()).delete(any());
    }
}
