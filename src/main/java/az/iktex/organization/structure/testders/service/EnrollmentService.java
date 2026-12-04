package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import jakarta.persistence.EntityNotFoundException;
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
            throw new IllegalStateException("Course " + course.getId() + " is full (capacity " + course.getCapacity() + ")");
        }
    }

    private Course findCourse(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Course not found: " + id));
    }
}
