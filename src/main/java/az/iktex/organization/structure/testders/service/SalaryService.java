package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Employee;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SalaryService {

    private static final BigDecimal MAX_SALARY = new BigDecimal("10000");

    // REQUIRED: çağıranın (EmployeeService.transfer) tranzaksiyasına QOŞULUR, yenisini açmır.
    // Burada exception atılsa, ortaq tranzaksiya rollback-only olur və departament dəyişikliyi də geri qaytarılır.
    @Transactional(propagation = Propagation.REQUIRED)
    public void raise(Employee employee, Integer percent) {
        if (percent == null || percent <= 0) {
            throw new IllegalArgumentException("Raise percent must be greater than 0");
        }
        BigDecimal newSalary = employee.getSalary()
                .multiply(BigDecimal.valueOf(100L + percent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        if (newSalary.compareTo(MAX_SALARY) > 0) {
            throw new IllegalStateException("New salary " + newSalary + " exceeds the limit " + MAX_SALARY);
        }
        employee.setSalary(newSalary);
    }
}
