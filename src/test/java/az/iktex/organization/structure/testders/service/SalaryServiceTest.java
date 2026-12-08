package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Employee;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SalaryServiceTest {

    private final SalaryService salaryService = new SalaryService();

    private static Employee employee(String salary) {
        Employee employee = new Employee();
        employee.setSalary(new BigDecimal(salary));
        return employee;
    }

    @Test
    void raise_increasesSalaryByPercent() {
        Employee employee = employee("1000");

        salaryService.raise(employee, 15);

        assertThat(employee.getSalary()).isEqualByComparingTo("1150.00");
    }

    @Test
    void raise_allowsExactlyMaxSalary() {
        Employee employee = employee("5000");

        salaryService.raise(employee, 100);

        assertThat(employee.getSalary()).isEqualByComparingTo("10000");
    }

    @Test
    void raise_throwsWhenPercentNull() {
        Employee employee = employee("1000");

        assertThatThrownBy(() -> salaryService.raise(employee, null))
                .isInstanceOf(InvalidRequestException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EMPLOYEE_INVALID_RAISE);
        assertThat(employee.getSalary()).isEqualByComparingTo("1000");
    }

    @Test
    void raise_throwsWhenPercentNotPositive() {
        Employee employee = employee("1000");

        assertThatThrownBy(() -> salaryService.raise(employee, 0))
                .isInstanceOf(InvalidRequestException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EMPLOYEE_INVALID_RAISE);
    }

    @Test
    void raise_throwsWhenNewSalaryOverLimit() {
        Employee employee = employee("9500");

        assertThatThrownBy(() -> salaryService.raise(employee, 10))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.EMPLOYEE_SALARY_LIMIT);
        assertThat(employee.getSalary()).isEqualByComparingTo("9500");
    }
}
