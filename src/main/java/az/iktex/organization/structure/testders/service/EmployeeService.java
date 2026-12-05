package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.InvalidRequestException;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.entity.Department;
import az.iktex.organization.structure.testders.entity.Employee;
import az.iktex.organization.structure.testders.enums.AuditStatus;
import az.iktex.organization.structure.testders.mapper.EmployeeMapper;
import az.iktex.organization.structure.testders.repository.DepartmentRepository;
import az.iktex.organization.structure.testders.repository.EmployeeRepository;
import az.iktex.organization.structure.testders.request.EmployeeRequest;
import az.iktex.organization.structure.testders.request.TransferRequest;
import az.iktex.organization.structure.testders.response.EmployeeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final EmployeeMapper employeeMapper;
    private final SalaryService salaryService;
    private final AuditLogService auditLogService;

    @Transactional(propagation = Propagation.REQUIRED)
    public EmployeeResponse create(EmployeeRequest request) {
        Department department = findDepartment(request.departmentId());
        if (employeeRepository.existsByNameAndSurnameAndDepartmentId(
                request.name(), request.surname(), request.departmentId())) {
            throw new AlreadyExistsException(ErrorCode.EMPLOYEE_ALREADY_EXISTS, request.name() + " " + request.surname());
        }
        Employee employee = employeeMapper.toEntity(request);
        department.addEmployee(employee);
        return employeeMapper.toResponse(employeeRepository.save(employee));
    }

    public EmployeeResponse getById(Long id) {
        return employeeMapper.toResponse(findEmployeeWithDepartment(id));
    }

    public List<EmployeeResponse> getByDepartment(Long departmentId) {
        if (!departmentRepository.existsById(departmentId)) {
            throw new NotFoundException(ErrorCode.DEPARTMENT_NOT_FOUND, departmentId);
        }
        return employeeMapper.toResponseList(employeeRepository.findAllByDepartmentId(departmentId));
    }

    public List<EmployeeResponse> getBySalaryRange(BigDecimal min, BigDecimal max) {
        if (min.compareTo(max) > 0) {
            throw new InvalidRequestException(ErrorCode.EMPLOYEE_SALARY_RANGE, min, max);
        }
        return employeeMapper.toResponseList(employeeRepository.findAllBySalaryBetween(min, max));
    }

    public BigDecimal getAverageSalary(Long departmentId) {
        if (!departmentRepository.existsById(departmentId)) {
            throw new NotFoundException(ErrorCode.DEPARTMENT_NOT_FOUND, departmentId);
        }
        Double average = employeeRepository.findAverageSalaryByDepartmentId(departmentId);
        return average == null
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(average).setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = findEmployeeWithDepartment(id);
        if (employeeRepository.existsByNameAndSurnameAndDepartmentIdAndIdNot(
                request.name(), request.surname(), request.departmentId(), id)) {
            throw new AlreadyExistsException(ErrorCode.EMPLOYEE_ALREADY_EXISTS, request.name() + " " + request.surname());
        }
        employeeMapper.updateEntity(request, employee);
        if (!employee.getDepartment().getId().equals(request.departmentId())) {
            employee.setDepartment(findDepartment(request.departmentId()));
        }
        return employeeMapper.toResponse(employee);
    }

    // REQUIRED: yeni tranzaksiya açır (və ya mövcuduna qoşulur).
    // SalaryService.raise da REQUIRED-dir, ona görə hər ikisi EYNİ tranzaksiyadadır:
    // maaş limiti keçəndə departament dəyişikliyi də geri qaytarılır.
    // AuditLogService.log isə REQUIRES_NEW-dur: audit ayrıca tranzaksiyada yazılır və rollback-dən təsirlənmir.
    @Transactional(propagation = Propagation.REQUIRED)
    public EmployeeResponse transfer(Long id, TransferRequest request) {
        try {
            Employee employee = findEmployeeWithDepartment(id);
            Long oldDepartmentId = employee.getDepartment().getId();
            employee.setDepartment(findDepartment(request.departmentId()));
            salaryService.raise(employee, request.raisePercent());
            auditLogService.log("TRANSFER", "Employee", id, AuditStatus.SUCCESS,
                    "Department " + oldDepartmentId + " -> " + request.departmentId()
                            + ", raise " + request.raisePercent() + "%, new salary " + employee.getSalary());
            return employeeMapper.toResponse(employee);
        } catch (RuntimeException ex) {
            auditLogService.log("TRANSFER", "Employee", id, AuditStatus.FAILED, ex.getMessage());
            throw ex;
        }
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void delete(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.EMPLOYEE_NOT_FOUND, id));
        employeeRepository.delete(employee);
    }

    private Employee findEmployeeWithDepartment(Long id) {
        return employeeRepository.findByIdWithDepartment(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.EMPLOYEE_NOT_FOUND, id));
    }

    private Department findDepartment(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.DEPARTMENT_NOT_FOUND, id));
    }
}
