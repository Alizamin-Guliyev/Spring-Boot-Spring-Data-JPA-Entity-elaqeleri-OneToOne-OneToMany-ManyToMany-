package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.entity.Employee;
import az.iktex.organization.structure.testders.entity.Student;
import az.iktex.organization.structure.testders.mapper.EmployeeMapper;
import az.iktex.organization.structure.testders.mapper.StudentMapper;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import az.iktex.organization.structure.testders.repository.EmployeeRepository;
import az.iktex.organization.structure.testders.repository.StudentRepository;
import az.iktex.organization.structure.testders.response.EmployeeResponse;
import az.iktex.organization.structure.testders.response.SalaryReportResponse;
import az.iktex.organization.structure.testders.response.StudentResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

// Hər isolation səviyyəsi üçün ayrıca metod var, çünki @Transactional(isolation = ...) annotasiyada sabit yazılır.
// Controller isolation parametrinə görə uyğun metodu çağırır (bean-in proxy-si üzərindən).
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class IsolationDemoService {

    private final EmployeeRepository employeeRepository;
    private final CourseRepository courseRepository;
    private final StudentRepository studentRepository;
    private final EmployeeMapper employeeMapper;
    private final StudentMapper studentMapper;

    // ---------- D1: Non-repeatable read ----------

    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public SalaryReportResponse salaryReportReadCommitted(Long departmentId, long delayMs) {
        return salaryReport(departmentId, delayMs, Isolation.READ_COMMITTED);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public SalaryReportResponse salaryReportRepeatableRead(Long departmentId, long delayMs) {
        return salaryReport(departmentId, delayMs, Isolation.REPEATABLE_READ);
    }

    // Entity yox, aggregate (JPQL avg) sorğusu istifadə olunur: entity ikinci dəfə oxunanda
    // first-level cache-dən (persistence context) gələrdi və bazadakı dəyişikliyi gizlədərdi.
    // avg isə hər dəfə bazaya gedir, ona görə isolation səviyyəsinin təsiri görünür.
    private SalaryReportResponse salaryReport(Long departmentId, long delayMs, Isolation isolation) {
        Double firstAvg = employeeRepository.findAverageSalaryByDepartmentId(departmentId);
        sleep(delayMs);
        Double secondAvg = employeeRepository.findAverageSalaryByDepartmentId(departmentId);
        return new SalaryReportResponse(firstAvg, secondAvg, isolation.name());
    }

    // ---------- D2: Lost update ----------

    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.READ_COMMITTED)
    public EmployeeResponse raiseReadCommitted(Long employeeId, BigDecimal amount, long delayMs) {
        return raise(employeeId, amount, delayMs);
    }

    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.REPEATABLE_READ)
    public EmployeeResponse raiseRepeatableRead(Long employeeId, BigDecimal amount, long delayMs) {
        return raise(employeeId, amount, delayMs);
    }

    // READ_COMMITTED: hər iki tranzaksiya köhnə maaşı oxuyur, hər biri +amount yazır, ikincisi birincini üstələyir.
    // REPEATABLE_READ: ikinci tranzaksiyanın UPDATE-i PostgreSQL-də
    // "could not serialize access due to concurrent update" ilə düşür (GlobalExceptionHandler -> 409).
    private EmployeeResponse raise(Long employeeId, BigDecimal amount, long delayMs) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EntityNotFoundException("Employee not found: " + employeeId));
        sleep(delayMs);
        // save() yoxdur: dirty checking commit zamanı UPDATE göndərir
        employee.setSalary(employee.getSalary().add(amount));
        return employeeMapper.toResponse(employee);
    }

    // ---------- D3: Write skew ----------

    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.REPEATABLE_READ)
    public StudentResponse enrollRepeatableRead(Long courseId, Long studentId, long delayMs) {
        return enroll(courseId, studentId, delayMs);
    }

    @Transactional(propagation = Propagation.REQUIRED, isolation = Isolation.SERIALIZABLE)
    public StudentResponse enrollSerializable(Long courseId, Long studentId, long delayMs) {
        return enroll(courseId, studentId, delayMs);
    }

    // REPEATABLE_READ: iki tranzaksiya eyni anda "0 tələbə var, yer var" görür və hər biri
    // student_course-a FƏRQLİ sətir yazır, konflikt yoxdur, kurs tutumu aşılır.
    // SERIALIZABLE: PostgreSQL oxuma/yazma asılılığını görür və birini 40001 ilə dayandırır (409).
    private StudentResponse enroll(Long courseId, Long studentId, long delayMs) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new EntityNotFoundException("Course not found: " + courseId));
        Student student = studentRepository.findByIdWithCourses(studentId)
                .orElseThrow(() -> new EntityNotFoundException("Student not found: " + studentId));
        if (studentRepository.existsByIdAndCoursesId(studentId, courseId)) {
            throw new IllegalStateException("Student " + studentId + " is already enrolled in course " + courseId);
        }
        long enrolled = studentRepository.countByCoursesId(courseId);
        if (enrolled >= course.getCapacity()) {
            throw new IllegalStateException("Course " + courseId + " is full (capacity " + course.getCapacity() + ")");
        }
        sleep(delayMs);
        student.addCourse(course);
        return studentMapper.toDetailResponse(student);
    }

    private void sleep(long delayMs) {
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting", ex);
        }
    }
}
