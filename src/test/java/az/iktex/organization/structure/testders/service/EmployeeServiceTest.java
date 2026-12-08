package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Department;
import az.iktex.organization.structure.testders.entity.Employee;
import az.iktex.organization.structure.testders.enums.AuditStatus;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.InvalidRequestException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.EmployeeMapper;
import az.iktex.organization.structure.testders.repository.DepartmentRepository;
import az.iktex.organization.structure.testders.repository.EmployeeRepository;
import az.iktex.organization.structure.testders.request.EmployeeRequest;
import az.iktex.organization.structure.testders.request.TransferRequest;
import az.iktex.organization.structure.testders.response.EmployeeResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private EmployeeMapper employeeMapper;
    @Mock
    private SalaryService salaryService;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private EmployeeService employeeService;

    private final EmployeeRequest request = new EmployeeRequest("Ali", "Quliyev", new BigDecimal("2000"), 1L);
    private final EmployeeResponse response = mock(EmployeeResponse.class);

    private static Department department(Long id) {
        Department department = new Department();
        department.setId(id);
        return department;
    }

    private static Employee employeeIn(Department department) {
        Employee employee = new Employee();
        employee.setSalary(new BigDecimal("1000"));
        department.addEmployee(employee);
        return employee;
    }

    @Test
    void create_savesEmployeeInDepartment() {
        Department department = department(1L);
        Employee employee = new Employee();
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(employeeRepository.existsByNameAndSurnameAndDepartmentId("Ali", "Quliyev", 1L)).thenReturn(false);
        when(employeeMapper.toEntity(request)).thenReturn(employee);
        when(employeeRepository.save(employee)).thenReturn(employee);
        when(employeeMapper.toResponse(employee)).thenReturn(response);

        assertThat(employeeService.create(request)).isSameAs(response);
        assertThat(employee.getDepartment()).isSameAs(department);
        assertThat(department.getEmployees()).containsExactly(employee);
    }

    @Test
    void create_throwsWhenDepartmentNotFound() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.create(request))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DEPARTMENT_NOT_FOUND);
    }

    @Test
    void create_throwsWhenEmployeeExists() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department(1L)));
        when(employeeRepository.existsByNameAndSurnameAndDepartmentId("Ali", "Quliyev", 1L)).thenReturn(true);

        assertThatThrownBy(() -> employeeService.create(request))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EMPLOYEE_ALREADY_EXISTS);
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void getById_returnsEmployee() {
        Employee employee = new Employee();
        when(employeeRepository.findByIdWithDepartment(5L)).thenReturn(Optional.of(employee));
        when(employeeMapper.toResponse(employee)).thenReturn(response);

        assertThat(employeeService.getById(5L)).isSameAs(response);
    }

    @Test
    void getById_throwsWhenNotFound() {
        when(employeeRepository.findByIdWithDepartment(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.getById(5L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EMPLOYEE_NOT_FOUND);
    }

    @Test
    void getByDepartment_returnsEmployees() {
        List<Employee> employees = List.of(new Employee());
        List<EmployeeResponse> responses = List.of(response);
        when(departmentRepository.existsById(1L)).thenReturn(true);
        when(employeeRepository.findAllByDepartmentId(1L)).thenReturn(employees);
        when(employeeMapper.toResponseList(employees)).thenReturn(responses);

        assertThat(employeeService.getByDepartment(1L)).isSameAs(responses);
    }

    @Test
    void getByDepartment_throwsWhenDepartmentNotFound() {
        when(departmentRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> employeeService.getByDepartment(1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DEPARTMENT_NOT_FOUND);
    }

    @Test
    void getBySalaryRange_returnsEmployees() {
        BigDecimal min = new BigDecimal("1000");
        BigDecimal max = new BigDecimal("3000");
        List<Employee> employees = List.of(new Employee());
        List<EmployeeResponse> responses = List.of(response);
        when(employeeRepository.findAllBySalaryBetween(min, max)).thenReturn(employees);
        when(employeeMapper.toResponseList(employees)).thenReturn(responses);

        assertThat(employeeService.getBySalaryRange(min, max)).isSameAs(responses);
    }

    @Test
    void getBySalaryRange_throwsWhenMinGreaterThanMax() {
        assertThatThrownBy(() -> employeeService.getBySalaryRange(new BigDecimal("3000"), new BigDecimal("1000")))
                .isInstanceOf(InvalidRequestException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EMPLOYEE_SALARY_RANGE);
        verify(employeeRepository, never()).findAllBySalaryBetween(any(), any());
    }

    @Test
    void getAverageSalary_returnsRoundedAverage() {
        when(departmentRepository.existsById(1L)).thenReturn(true);
        when(employeeRepository.findAverageSalaryByDepartmentId(1L)).thenReturn(1234.5678);

        assertThat(employeeService.getAverageSalary(1L)).isEqualByComparingTo("1234.57");
    }

    @Test
    void getAverageSalary_returnsZeroWhenNoEmployees() {
        when(departmentRepository.existsById(1L)).thenReturn(true);
        when(employeeRepository.findAverageSalaryByDepartmentId(1L)).thenReturn(null);

        assertThat(employeeService.getAverageSalary(1L)).isEqualTo(BigDecimal.ZERO);
    }

    @Test
    void getAverageSalary_throwsWhenDepartmentNotFound() {
        when(departmentRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> employeeService.getAverageSalary(1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DEPARTMENT_NOT_FOUND);
    }

    @Test
    void update_sameDepartment_doesNotReloadDepartment() {
        Employee employee = employeeIn(department(1L));
        when(employeeRepository.findByIdWithDepartment(5L)).thenReturn(Optional.of(employee));
        when(employeeRepository.existsByNameAndSurnameAndDepartmentIdAndIdNot("Ali", "Quliyev", 1L, 5L)).thenReturn(false);
        when(employeeMapper.toResponse(employee)).thenReturn(response);

        assertThat(employeeService.update(5L, request)).isSameAs(response);
        verify(employeeMapper).updateEntity(request, employee);
        verify(departmentRepository, never()).findById(anyLong());
    }

    @Test
    void update_otherDepartment_movesEmployee() {
        Employee employee = employeeIn(department(2L));
        Department newDepartment = department(1L);
        when(employeeRepository.findByIdWithDepartment(5L)).thenReturn(Optional.of(employee));
        when(employeeRepository.existsByNameAndSurnameAndDepartmentIdAndIdNot("Ali", "Quliyev", 1L, 5L)).thenReturn(false);
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(newDepartment));
        when(employeeMapper.toResponse(employee)).thenReturn(response);

        assertThat(employeeService.update(5L, request)).isSameAs(response);
        assertThat(employee.getDepartment()).isSameAs(newDepartment);
    }

    @Test
    void update_throwsWhenEmployeeExistsInDepartment() {
        when(employeeRepository.findByIdWithDepartment(5L)).thenReturn(Optional.of(employeeIn(department(1L))));
        when(employeeRepository.existsByNameAndSurnameAndDepartmentIdAndIdNot("Ali", "Quliyev", 1L, 5L)).thenReturn(true);

        assertThatThrownBy(() -> employeeService.update(5L, request))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EMPLOYEE_ALREADY_EXISTS);
        verify(employeeMapper, never()).updateEntity(any(), any());
    }

    @Test
    void transfer_movesEmployeeRaisesSalaryAndLogsSuccess() {
        Employee employee = employeeIn(department(2L));
        Department newDepartment = department(1L);
        TransferRequest transfer = new TransferRequest(1L, 10);
        when(employeeRepository.findByIdWithDepartment(5L)).thenReturn(Optional.of(employee));
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(newDepartment));
        when(employeeMapper.toResponse(employee)).thenReturn(response);

        assertThat(employeeService.transfer(5L, transfer)).isSameAs(response);
        assertThat(employee.getDepartment()).isSameAs(newDepartment);
        verify(salaryService).raise(employee, 10);
        verify(auditLogService).log("TRANSFER", "Employee", 5L, AuditStatus.SUCCESS,
                "Department 2 -> 1, raise 10%, new salary 1000");
        verify(auditLogService, never()).log(any(), any(), any(), eq(AuditStatus.FAILED), any());
    }

    @Test
    void transfer_logsFailureAndRethrows() {
        Employee employee = employeeIn(department(2L));
        TransferRequest transfer = new TransferRequest(1L, 500);
        BusinessException limit = new BusinessException(ErrorCode.EMPLOYEE_SALARY_LIMIT, "6000", "10000");
        when(employeeRepository.findByIdWithDepartment(5L)).thenReturn(Optional.of(employee));
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department(1L)));
        doThrow(limit).when(salaryService).raise(employee, 500);

        assertThatThrownBy(() -> employeeService.transfer(5L, transfer)).isSameAs(limit);
        verify(auditLogService).log("TRANSFER", "Employee", 5L, AuditStatus.FAILED, limit.getMessage());
        verify(auditLogService, never()).log(any(), any(), any(), eq(AuditStatus.SUCCESS), any());
    }

    @Test
    void delete_deletesEmployee() {
        Employee employee = new Employee();
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(employee));

        employeeService.delete(5L);

        verify(employeeRepository).delete(employee);
    }

    @Test
    void delete_throwsWhenNotFound() {
        when(employeeRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.delete(5L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EMPLOYEE_NOT_FOUND);
        verify(employeeRepository, never()).delete(any());
    }
}
