package az.iktex.organization.structure.testders.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import az.iktex.organization.structure.testders.request.BookRequest;
import az.iktex.organization.structure.testders.response.BookResponse;
import az.iktex.organization.structure.testders.service.BookService;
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

import java.math.BigDecimal;
import java.util.List;

@Tag(name = "Book", description = "Kitablar və müəllif əlaqələri")
@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    @Operation(summary = "Kitab yarat", description = "201 qaytarır. Validasiya xətası 400 (ERR-1000). Belə kitab varsa 409 (ERR-2501)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookResponse create(@Valid @RequestBody BookRequest request) {
        return bookService.create(request);
    }

    @Operation(summary = "Kitabı id ilə al (müəllifləri ilə)", description = "Tapılmasa 404 (ERR-2500)")
    @GetMapping("/{id}")
    public BookResponse getById(@PathVariable Long id) {
        return bookService.getById(id);
    }

    @Operation(summary = "Bütün kitablar (title ilə axtarış)", description = "Siyahı qaytarır (boş ola bilər). Gözlənilməz xəta olarsa 500 (ERR-1001)")
    @GetMapping
    public List<BookResponse> getAll(@RequestParam(required = false) String title) {
        return bookService.getAll(title);
    }

    @Operation(summary = "Qiyməti verilən məbləğdən ucuz kitablar", description = "price yoxdursa 400 (ERR-1004), rəqəm deyilsə 400 (ERR-1003)")
    @GetMapping("/cheaper-than")
    public List<BookResponse> getCheaperThan(@RequestParam BigDecimal price) {
        return bookService.getCheaperThan(price);
    }

    @Operation(summary = "Kitabı yenilə", description = "Validasiya xətası 400 (ERR-1000). Tapılmasa 404 (ERR-2500). Belə kitab varsa 409 (ERR-2501)")
    @PutMapping("/{id}")
    public BookResponse update(@PathVariable Long id, @Valid @RequestBody BookRequest request) {
        return bookService.update(id, request);
    }

    @Operation(summary = "Kitabı sil", description = "204 qaytarır. Tapılmasa 404 (ERR-2500)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        bookService.delete(id);
    }

    @Operation(summary = "Kitaba müəllif bağla", description = "201 qaytarır. Tapılmasa 404 (ERR-2500 / ERR-2400). Artıq bağlıdırsa 409 (ERR-2502)")
    @PostMapping("/{bookId}/authors/{authorId}")
    @ResponseStatus(HttpStatus.CREATED)
    public BookResponse addAuthor(@PathVariable Long bookId, @PathVariable Long authorId) {
        return bookService.addAuthor(bookId, authorId);
    }

    @Operation(summary = "Müəllifi kitabdan ayır", description = "204 qaytarır. Bağlı deyilsə 404 (ERR-2503)")
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{bookId}/authors/{authorId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeAuthor(@PathVariable Long bookId, @PathVariable Long authorId) {
        bookService.removeAuthor(bookId, authorId);
    }
}
