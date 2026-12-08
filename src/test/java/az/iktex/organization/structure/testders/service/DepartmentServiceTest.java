package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Department;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.BusinessException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.DepartmentMapper;
import az.iktex.organization.structure.testders.repository.DepartmentRepository;
import az.iktex.organization.structure.testders.request.DepartmentRequest;
import az.iktex.organization.structure.testders.response.DepartmentResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {

    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private DepartmentMapper departmentMapper;

    @InjectMocks
    private DepartmentService departmentService;

    private final DepartmentRequest request = new DepartmentRequest("IT", "Bakı", "+994501234567");
    private final DepartmentResponse response = mock(DepartmentResponse.class);

    @Test
    void create_savesNewDepartment() {
        Department department = new Department();
        when(departmentRepository.existsByName("IT")).thenReturn(false);
        when(departmentMapper.toEntity(request)).thenReturn(department);
        when(departmentRepository.save(department)).thenReturn(department);
        when(departmentMapper.toResponse(department)).thenReturn(response);

        assertThat(departmentService.create(request)).isSameAs(response);
    }

    @Test
    void create_throwsWhenNameExists() {
        when(departmentRepository.existsByName("IT")).thenReturn(true);

        assertThatThrownBy(() -> departmentService.create(request))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DEPARTMENT_ALREADY_EXISTS);
        verify(departmentRepository, never()).save(any());
    }

    @Test
    void getById_returnsDepartmentWithEmployees() {
        Department department = new Department();
        when(departmentRepository.findByIdWithEmployees(1L)).thenReturn(Optional.of(department));
        when(departmentMapper.toResponse(department)).thenReturn(response);

        assertThat(departmentService.getById(1L)).isSameAs(response);
    }

    @Test
    void getById_throwsWhenNotFound() {
        when(departmentRepository.findByIdWithEmployees(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> departmentService.getById(1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DEPARTMENT_NOT_FOUND);
    }

    @Test
    void getAll_returnsAllDepartments() {
        List<Department> departments = List.of(new Department());
        List<DepartmentResponse> responses = List.of(response);
        when(departmentRepository.findAll()).thenReturn(departments);
        when(departmentMapper.toResponseList(departments)).thenReturn(responses);

        assertThat(departmentService.getAll()).isSameAs(responses);
    }

    @Test
    void getWithoutEmployees_returnsEmptyDepartments() {
        List<Department> departments = List.of(new Department());
        List<DepartmentResponse> responses = List.of(response);
        when(departmentRepository.findByEmployeesIsEmpty()).thenReturn(departments);
        when(departmentMapper.toResponseList(departments)).thenReturn(responses);

        assertThat(departmentService.getWithoutEmployees()).isSameAs(responses);
    }

    @Test
    void update_updatesDepartment() {
        Department department = new Department();
        when(departmentRepository.findByIdWithEmployees(1L)).thenReturn(Optional.of(department));
        when(departmentRepository.existsByNameAndIdNot("IT", 1L)).thenReturn(false);
        when(departmentMapper.toResponse(department)).thenReturn(response);

        assertThat(departmentService.update(1L, request)).isSameAs(response);
        verify(departmentMapper).updateEntity(request, department);
    }

    @Test
    void update_throwsWhenNameUsedByAnotherDepartment() {
        when(departmentRepository.findByIdWithEmployees(1L)).thenReturn(Optional.of(new Department()));
        when(departmentRepository.existsByNameAndIdNot("IT", 1L)).thenReturn(true);

        assertThatThrownBy(() -> departmentService.update(1L, request))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DEPARTMENT_NAME_USED);
        verify(departmentMapper, never()).updateEntity(any(), any());
    }

    @Test
    void delete_deletesEmptyDepartment() {
        Department department = new Department();
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(departmentRepository.hasEmployees(1L)).thenReturn(false);

        departmentService.delete(1L);

        verify(departmentRepository).delete(department);
    }

    @Test
    void delete_throwsWhenNotFound() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> departmentService.delete(1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DEPARTMENT_NOT_FOUND);
    }

    @Test
    void delete_throwsWhenDepartmentHasEmployees() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(new Department()));
        when(departmentRepository.hasEmployees(1L)).thenReturn(true);

        assertThatThrownBy(() -> departmentService.delete(1L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.DEPARTMENT_HAS_EMPLOYEES);
        verify(departmentRepository, never()).delete(any());
    }
}
