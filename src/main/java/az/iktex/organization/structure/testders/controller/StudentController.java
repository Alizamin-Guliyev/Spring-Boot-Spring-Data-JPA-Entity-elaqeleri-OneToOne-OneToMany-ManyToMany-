package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import az.iktex.organization.structure.testders.request.StudentRequest;
import az.iktex.organization.structure.testders.response.StudentResponse;
import az.iktex.organization.structure.testders.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Student", description = "Tələbələr və onların kurslara yazılması")
@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;

    @Operation(summary = "Tələbə yarat", description = "201 qaytarır. Validasiya xətası 400 (ERR-1000)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudentResponse create(@Valid @RequestBody StudentRequest request) {
        return studentService.create(request);
    }

    @Operation(summary = "Tələbəni id ilə al (kursları ilə)", description = "Tapılmasa 404 (ERR-2000)")
    @GetMapping("/{id}")
    public StudentResponse getById(@PathVariable Long id) {
        return studentService.getById(id);
    }

    @Operation(summary = "Bütün tələbələr", description = "Siyahı qaytarır (boş ola bilər). Gözlənilməz xəta olarsa 500 (ERR-1001)")
    @GetMapping
    public List<StudentResponse> getAll() {
        return studentService.getAll();
    }

    @Operation(summary = "Kursu olmayan tələbələr", description = "Siyahı qaytarır (boş ola bilər). Gözlənilməz xəta olarsa 500 (ERR-1001)")
    @GetMapping("/without-courses")
    public List<StudentResponse> getWithoutCourses() {
        return studentService.getWithoutCourses();
    }

    @Operation(summary = "Tələbəni yenilə", description = "Validasiya xətası 400 (ERR-1000). Tapılmasa 404 (ERR-2000)")
    @PutMapping("/{id}")
    public StudentResponse update(@PathVariable Long id, @Valid @RequestBody StudentRequest request) {
        return studentService.update(id, request);
    }

    @Operation(summary = "Tələbəni sil", description = "204 qaytarır. Tapılmasa 404 (ERR-2000)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        studentService.delete(id);
    }

    @Operation(summary = "Tələbəni kursa yaz", description = "Tələbə tapılmasa 404 (ERR-2000), kurs tapılmasa 404 (ERR-2100). Artıq yazılıbsa 409 (ERR-2001), kurs doludursa 409 (ERR-2103)")
    @PostMapping("/{studentId}/courses/{courseId}")
    @ResponseStatus(HttpStatus.CREATED)
    public StudentResponse enroll(@PathVariable Long studentId, @PathVariable Long courseId) {
        return studentService.enroll(studentId, courseId);
    }

    @Operation(summary = "Tələbəni kursdan çıxar", description = "204 qaytarır. Tapılmasa 404 (ERR-2000 / ERR-2100). Kursa yazılmayıbsa 409 (ERR-2002)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{studentId}/courses/{courseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unenroll(@PathVariable Long studentId, @PathVariable Long courseId) {
        studentService.unenroll(studentId, courseId);
    }
}
