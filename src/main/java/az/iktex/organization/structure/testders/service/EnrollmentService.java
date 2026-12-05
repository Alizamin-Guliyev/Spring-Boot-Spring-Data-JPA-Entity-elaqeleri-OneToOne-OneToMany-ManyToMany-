package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnrollmentService {

    private final CourseRepository courseRepository;

    // MANDATORY: mövcud tranzaksiya MÜTLƏQ olmalıdır. Yalnız StudentService.enroll içindən çağırılır.
    // Tranzaksiyasız çağırılsa (məs. TxDemoController), Spring IllegalTransactionStateException atır.
    @Transactional(propagation = Propagation.MANDATORY)
    public void reserveSeat(Long courseId) {
        Course course = findCourse(courseId);
        int enrolled = courseRepository.countStudentsByCourseId(course.getId());
        if (enrolled >= course.getCapacity()) {
            throw new BusinessException(ErrorCode.COURSE_FULL, course.getId(), course.getCapacity());
        }
    }

    private Course findCourse(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.COURSE_NOT_FOUND, id));
    }
}
