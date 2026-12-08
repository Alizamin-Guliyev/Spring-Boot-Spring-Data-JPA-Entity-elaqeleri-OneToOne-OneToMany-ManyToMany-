package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Course;
import az.iktex.organization.structure.testders.entity.Employee;
import az.iktex.organization.structure.testders.entity.Student;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.EmployeeMapper;
import az.iktex.organization.structure.testders.mapper.StudentMapper;
import az.iktex.organization.structure.testders.repository.CourseRepository;
import az.iktex.organization.structure.testders.repository.EmployeeRepository;
import az.iktex.organization.structure.testders.repository.StudentRepository;
import az.iktex.organization.structure.testders.response.EmployeeResponse;
import az.iktex.organization.structure.testders.response.SalaryReportResponse;
import az.iktex.organization.structure.testders.response.StudentResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IsolationDemoServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private CourseRepository courseRepository;
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private EmployeeMapper employeeMapper;
    @Mock
    private StudentMapper studentMapper;

    @InjectMocks
    private IsolationDemoService isolationDemoService;

    @AfterEach
    void clearInterruptFlag() {
        // interrupt testi thread-in bayrağını qoyur – növbəti testlərə təsir etməsin
        Thread.interrupted();
    }

    private static Course course(int capacity) {
        Course course = new Course();
        course.setId(1L);
        course.setCapacity(capacity);
        return course;
    }

    // ---------- D1 ----------

    @Test
    void salaryReportReadCommitted_returnsBothAverages() {
        when(employeeRepository.findAverageSalaryByDepartmentId(1L)).thenReturn(1000.0, 1500.0);

        SalaryReportResponse report = isolationDemoService.salaryReportReadCommitted(1L, 0);

        assertThat(report).isEqualTo(new SalaryReportResponse(1000.0, 1500.0, "READ_COMMITTED"));
    }

    @Test
    void salaryReportRepeatableRead_returnsBothAverages() {
        when(employeeRepository.findAverageSalaryByDepartmentId(1L)).thenReturn(1000.0, 1000.0);

        SalaryReportResponse report = isolationDemoService.salaryReportRepeatableRead(1L, 0);

        assertThat(report).isEqualTo(new SalaryReportResponse(1000.0, 1000.0, "REPEATABLE_READ"));
    }

    @Test
    void salaryReport_throwsWhenThreadInterruptedDuringSleep() {
        when(employeeRepository.findAverageSalaryByDepartmentId(1L)).thenReturn(1000.0);
        Thread.currentThread().interrupt();

        assertThatThrownBy(() -> isolationDemoService.salaryReportReadCommitted(1L, 1000))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INTERNAL_ERROR);
        // sleep interrupt bayrağını yenidən qoyur
        assertThat(Thread.currentThread().isInterrupted()).isTrue();
    }

    // ---------- D2 ----------

    @Test
    void raiseReadCommitted_addsAmountToSalary() {
        Employee employee = new Employee();
        employee.setSalary(new BigDecimal("1000"));
        EmployeeResponse response = mock(EmployeeResponse.class);
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(employee));
        when(employeeMapper.toResponse(employee)).thenReturn(response);

        assertThat(isolationDemoService.raiseReadCommitted(5L, new BigDecimal("100"), 0)).isSameAs(response);
        assertThat(employee.getSalary()).isEqualByComparingTo("1100");
    }

    @Test
    void raiseRepeatableRead_addsAmountToSalary() {
        Employee employee = new Employee();
        employee.setSalary(new BigDecimal("1000"));
        EmployeeResponse response = mock(EmployeeResponse.class);
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(employee));
        when(employeeMapper.toResponse(employee)).thenReturn(response);

        assertThat(isolationDemoService.raiseRepeatableRead(5L, new BigDecimal("50"), 0)).isSameAs(response);
        assertThat(employee.getSalary()).isEqualByComparingTo("1050");
    }

    @Test
    void raise_throwsWhenEmployeeNotFound() {
        when(employeeRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> isolationDemoService.raiseReadCommitted(5L, BigDecimal.TEN, 0))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EMPLOYEE_NOT_FOUND);
    }

    // ---------- D3 ----------

    @Test
    void enrollRepeatableRead_addsCourseWhenSeatAvailable() {
        Course course = course(2);
        Student student = new Student();
        StudentResponse response = mock(StudentResponse.class);
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(studentRepository.findByIdWithCourses(3L)).thenReturn(Optional.of(student));
        when(studentRepository.existsByIdAndCoursesId(3L, 1L)).thenReturn(false);
        when(studentRepository.countByCoursesId(1L)).thenReturn(1L);
        when(studentMapper.toDetailResponse(student)).thenReturn(response);

        assertThat(isolationDemoService.enrollRepeatableRead(1L, 3L, 0)).isSameAs(response);
        assertThat(student.getCourses()).containsExactly(course);
    }

    @Test
    void enrollSerializable_addsCourseWhenSeatAvailable() {
        Course course = course(2);
        Student student = new Student();
        StudentResponse response = mock(StudentResponse.class);
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(studentRepository.findByIdWithCourses(3L)).thenReturn(Optional.of(student));
        when(studentRepository.existsByIdAndCoursesId(3L, 1L)).thenReturn(false);
        when(studentRepository.countByCoursesId(1L)).thenReturn(0L);
        when(studentMapper.toDetailResponse(student)).thenReturn(response);

        assertThat(isolationDemoService.enrollSerializable(1L, 3L, 0)).isSameAs(response);
        assertThat(course.getStudents()).containsExactly(student);
    }

    @Test
    void enroll_throwsWhenCourseNotFound() {
        when(courseRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> isolationDemoService.enrollRepeatableRead(1L, 3L, 0))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.COURSE_NOT_FOUND);
    }

    @Test
    void enroll_throwsWhenStudentNotFound() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course(2)));
        when(studentRepository.findByIdWithCourses(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> isolationDemoService.enrollRepeatableRead(1L, 3L, 0))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.STUDENT_NOT_FOUND);
    }

    @Test
    void enroll_throwsWhenAlreadyEnrolled() {
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course(2)));
        when(studentRepository.findByIdWithCourses(3L)).thenReturn(Optional.of(new Student()));
        when(studentRepository.existsByIdAndCoursesId(3L, 1L)).thenReturn(true);

        assertThatThrownBy(() -> isolationDemoService.enrollRepeatableRead(1L, 3L, 0))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.STUDENT_ALREADY_ENROLLED);
    }

    @Test
    void enroll_throwsWhenCourseFull() {
        Student student = new Student();
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course(2)));
        when(studentRepository.findByIdWithCourses(3L)).thenReturn(Optional.of(student));
        when(studentRepository.existsByIdAndCoursesId(3L, 1L)).thenReturn(false);
        when(studentRepository.countByCoursesId(1L)).thenReturn(2L);

        assertThatThrownBy(() -> isolationDemoService.enrollSerializable(1L, 3L, 0))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.COURSE_FULL);
        assertThat(student.getCourses()).isEmpty();
    }
}
