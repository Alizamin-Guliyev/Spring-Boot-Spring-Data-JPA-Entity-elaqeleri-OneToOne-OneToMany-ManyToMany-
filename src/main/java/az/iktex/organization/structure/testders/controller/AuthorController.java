package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import az.iktex.organization.structure.testders.request.AuthorRequest;
import az.iktex.organization.structure.testders.response.AuthorResponse;
import az.iktex.organization.structure.testders.response.BookResponse;
import az.iktex.organization.structure.testders.service.AuthorService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Author", description = "Müəlliflər")
@RestController
@RequestMapping("/api/authors")
@RequiredArgsConstructor
public class AuthorController {

    private final AuthorService authorService;

    @Operation(summary = "Müəllif yarat", description = "201 qaytarır. Validasiya xətası 400 (ERR-1000). Belə müəllif varsa 409 (ERR-2401)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AuthorResponse create(@Valid @RequestBody AuthorRequest request) {
        return authorService.create(request);
    }

    @Operation(summary = "Müəllifi id ilə al", description = "Tapılmasa 404 (ERR-2400)")
    @GetMapping("/{id}")
    public AuthorResponse getById(@PathVariable Long id) {
        return authorService.getById(id);
    }

    @Operation(summary = "Bütün müəlliflər (country ilə filtr)", description = "country verilərsə nəticə query cache-də saxlanır")
    @GetMapping
    public List<AuthorResponse> getAll(@RequestParam(required = false) String country) {
        return authorService.getAll(country);
    }

    @Operation(summary = "Kitabı olmayan müəlliflər", description = "Siyahı qaytarır (boş ola bilər). Gözlənilməz xəta olarsa 500 (ERR-1001)")
    @GetMapping("/without-books")
    public List<AuthorResponse> getWithoutBooks() {
        return authorService.getWithoutBooks();
    }

    @Operation(summary = "Müəllifin kitabları", description = "Tapılmasa 404 (ERR-2400)")
    @GetMapping("/{id}/books")
    public List<BookResponse> getBooks(@PathVariable Long id) {
        return authorService.getBooks(id);
    }

    @Operation(summary = "Müəllifi yenilə", description = "Validasiya xətası 400 (ERR-1000). Tapılmasa 404 (ERR-2400). Belə müəllif varsa 409 (ERR-2401)")
    @PutMapping("/{id}")
    public AuthorResponse update(@PathVariable Long id, @Valid @RequestBody AuthorRequest request) {
        return authorService.update(id, request);
    }

    @Operation(summary = "Müəllifi sil", description = "204 qaytarır. Tapılmasa 404 (ERR-2400)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        authorService.delete(id);
    }
}
