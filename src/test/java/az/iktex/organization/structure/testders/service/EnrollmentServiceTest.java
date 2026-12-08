package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EnrollmentServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private EnrollmentService enrollmentService;

    private static Course course(int capacity) {
        Course course = new Course();
        course.setId(1L);
        course.setCapacity(capacity);
        return course;
    }

    @Test
    void reserveSeat_passesWhenSeatAvailable() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course(3)));
        when(courseRepository.countStudentsByCourseId(1L)).thenReturn(2);

        assertThatCode(() -> enrollmentService.reserveSeat(1L)).doesNotThrowAnyException();
    }

    @Test
    void reserveSeat_throwsWhenCourseFull() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course(3)));
        when(courseRepository.countStudentsByCourseId(1L)).thenReturn(3);

        assertThatThrownBy(() -> enrollmentService.reserveSeat(1L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.COURSE_FULL);
    }

    @Test
    void reserveSeat_throwsWhenCourseNotFound() {
        when(courseRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> enrollmentService.reserveSeat(1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.COURSE_NOT_FOUND);
    }
}
