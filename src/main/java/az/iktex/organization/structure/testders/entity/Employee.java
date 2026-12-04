package az.iktex.organization.structure.testders.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Check;

import java.math.BigDecimal;

// Employee L2 cache-də SAXLANILMIR:
// maaş (salary) tez-tez dəyişir və Hissə D-də eyni işçinin maaşı paralel tranzaksiyalarla yazılır.
// Cache-lənsəydi, hər yazıda region-u yeniləmək/kilidləmək lazım olardı (READ_WRITE soft-lock),
// tez-tez dəyişən məlumatda hit az olar, xərc isə çox. Həm də isolation testlərində
// köhnə dəyərin cache-dən gəlməsi nəticələri qarışdırardı. Ona görə hər dəfə bazadan oxunur.
@Entity
@Table(name = "employees")
@Check(name = "chk_employee_salary", constraints = "salary > 0")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Column(name = "surname", nullable = false, length = 50)
    private String surname;

    @Column(name = "salary", nullable = false, precision = 10, scale = 2)
    private BigDecimal salary;

    // Owner tərəf: department_id sütunu bu cədvəldədir.
    // Cascade YOXDUR: işçi silinəndə departament qalmalıdır.
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_employee_department"))
    private Department department;
}
