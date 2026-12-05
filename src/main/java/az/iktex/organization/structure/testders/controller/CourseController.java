package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import az.iktex.organization.structure.testders.request.CourseRequest;
import az.iktex.organization.structure.testders.response.CourseResponse;
import az.iktex.organization.structure.testders.response.StudentResponse;
import az.iktex.organization.structure.testders.service.CourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Course", description = "Kurslar")
@RestController
@RequestMapping("/api/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @Operation(summary = "Kurs yarat", description = "201 qaytarır. Validasiya xətası 400 (ERR-1000). Eyni adda kurs varsa 409 (ERR-2101)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CourseResponse create(@Valid @RequestBody CourseRequest request) {
        return courseService.create(request);
    }

    @Operation(summary = "Bütün kurslar", description = "Siyahı qaytarır (boş ola bilər). Gözlənilməz xəta olarsa 500 (ERR-1001)")
    @GetMapping
    public List<CourseResponse> getAll() {
        return courseService.getAll();
    }

    @Operation(summary = "Kursu id ilə al", description = "L2 cache-dən oxuna bilər. Tapılmasa 404 (ERR-2100)")
    @GetMapping("/{id}")
    public CourseResponse getById(@PathVariable Long id) {
        return courseService.getById(id);
    }

    @Operation(summary = "Tələbənin kursları", description = "Tələbə tapılmasa 404 (ERR-2000)")
    @GetMapping("/student/{studentId}")
    public List<CourseResponse> getByStudent(@PathVariable Long studentId) {
        return courseService.getByStudent(studentId);
    }

    @Operation(summary = "Kursun tələbələri", description = "Tapılmasa 404 (ERR-2100)")
    @GetMapping("/{id}/students")
    public List<StudentResponse> getStudents(@PathVariable Long id) {
        return courseService.getStudents(id);
    }

    @Operation(summary = "Kursdakı tələbə sayı", description = "Tapılmasa 404 (ERR-2100)")
    @GetMapping("/{id}/students/count")
    public long countStudents(@PathVariable Long id) {
        return courseService.countStudents(id);
    }

    @Operation(summary = "Kursu yenilə", description = "Validasiya xətası 400 (ERR-1000). Tapılmasa 404 (ERR-2100). Ad başqa kursdadırsa 409 (ERR-2102)")
    @PutMapping("/{id}")
    public CourseResponse update(@PathVariable Long id, @Valid @RequestBody CourseRequest request) {
        return courseService.update(id, request);
    }

    // Bulk update (@Modifying JPQL) – "courses" cache region-unu təmizləyir
    @Operation(summary = "Kursun tutumunu dəyiş (bulk update)", description = "204 qaytarır. Tutum 0-dan kiçikdirsə 400 (ERR-2104). Tapılmasa 404 (ERR-2100)")
    @PatchMapping("/{id}/capacity")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateCapacity(@PathVariable Long id, @RequestParam Integer capacity) {
        courseService.updateCapacity(id, capacity);
    }

    @Operation(summary = "Kursu sil", description = "204 qaytarır. Tapılmasa 404 (ERR-2100)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        courseService.delete(id);
    }
}
