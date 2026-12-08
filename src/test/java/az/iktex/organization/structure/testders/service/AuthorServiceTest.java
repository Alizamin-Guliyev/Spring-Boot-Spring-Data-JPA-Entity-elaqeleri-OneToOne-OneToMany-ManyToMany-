package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Author;
import az.iktex.organization.structure.testders.entity.Book;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.AuthorMapper;
import az.iktex.organization.structure.testders.mapper.BookMapper;
import az.iktex.organization.structure.testders.repository.AuthorRepository;
import az.iktex.organization.structure.testders.repository.BookRepository;
import az.iktex.organization.structure.testders.request.AuthorRequest;
import az.iktex.organization.structure.testders.response.AuthorResponse;
import az.iktex.organization.structure.testders.response.BookResponse;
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
class AuthorServiceTest {

    @Mock
    private AuthorRepository authorRepository;
    @Mock
    private BookRepository bookRepository;
    @Mock
    private AuthorMapper authorMapper;
    @Mock
    private BookMapper bookMapper;

    @InjectMocks
    private AuthorService authorService;

    private final AuthorRequest request = new AuthorRequest("Nizami", "Gəncəvi", "AZ");
    private final AuthorResponse response = mock(AuthorResponse.class);

    @Test
    void create_savesNewAuthor() {
        Author author = new Author();
        when(authorRepository.existsByNameAndSurname("Nizami", "Gəncəvi")).thenReturn(false);
        when(authorMapper.toEntity(request)).thenReturn(author);
        when(authorRepository.save(author)).thenReturn(author);
        when(authorMapper.toResponse(author)).thenReturn(response);

        assertThat(authorService.create(request)).isSameAs(response);
    }

    @Test
    void create_throwsWhenAuthorExists() {
        when(authorRepository.existsByNameAndSurname("Nizami", "Gəncəvi")).thenReturn(true);

        assertThatThrownBy(() -> authorService.create(request))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.AUTHOR_ALREADY_EXISTS);
        verify(authorRepository, never()).save(any());
    }

    @Test
    void getById_returnsAuthor() {
        Author author = new Author();
        when(authorRepository.findById(1L)).thenReturn(Optional.of(author));
        when(authorMapper.toResponse(author)).thenReturn(response);

        assertThat(authorService.getById(1L)).isSameAs(response);
    }

    @Test
    void getById_throwsWhenNotFound() {
        when(authorRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authorService.getById(1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.AUTHOR_NOT_FOUND);
    }

    @Test
    void getAll_withoutCountry_returnsAll() {
        List<Author> authors = List.of(new Author());
        List<AuthorResponse> responses = List.of(response);
        when(authorRepository.findAll()).thenReturn(authors);
        when(authorMapper.toResponseList(authors)).thenReturn(responses);

        assertThat(authorService.getAll(null)).isSameAs(responses);
        verify(authorRepository, never()).findAllByCountry(any());
    }

    @Test
    void getAll_withCountry_filtersByCountry() {
        List<Author> authors = List.of(new Author());
        List<AuthorResponse> responses = List.of(response);
        when(authorRepository.findAllByCountry("AZ")).thenReturn(authors);
        when(authorMapper.toResponseList(authors)).thenReturn(responses);

        assertThat(authorService.getAll("AZ")).isSameAs(responses);
        verify(authorRepository, never()).findAll();
    }

    @Test
    void getWithoutBooks_returnsAuthorsWithoutBooks() {
        List<Author> authors = List.of(new Author());
        List<AuthorResponse> responses = List.of(response);
        when(authorRepository.findAllWithoutBooks()).thenReturn(authors);
        when(authorMapper.toResponseList(authors)).thenReturn(responses);

        assertThat(authorService.getWithoutBooks()).isSameAs(responses);
    }

    @Test
    void getBooks_returnsBooksOfAuthor() {
        List<Book> books = List.of(new Book());
        List<BookResponse> responses = List.of(mock(BookResponse.class));
        when(authorRepository.existsById(1L)).thenReturn(true);
        when(bookRepository.findAllByAuthorId(1L)).thenReturn(books);
        when(bookMapper.toResponseList(books)).thenReturn(responses);

        assertThat(authorService.getBooks(1L)).isSameAs(responses);
    }

    @Test
    void getBooks_throwsWhenAuthorNotFound() {
        when(authorRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> authorService.getBooks(1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.AUTHOR_NOT_FOUND);
        verify(bookRepository, never()).findAllByAuthorId(any());
    }

    @Test
    void update_updatesAuthor() {
        Author author = new Author();
        when(authorRepository.findById(1L)).thenReturn(Optional.of(author));
        when(authorRepository.existsByNameAndSurnameAndIdNot("Nizami", "Gəncəvi", 1L)).thenReturn(false);
        when(authorMapper.toResponse(author)).thenReturn(response);

        assertThat(authorService.update(1L, request)).isSameAs(response);
        verify(authorMapper).updateEntity(request, author);
    }

    @Test
    void update_throwsWhenNameUsedByAnotherAuthor() {
        Author author = new Author();
        when(authorRepository.findById(1L)).thenReturn(Optional.of(author));
        when(authorRepository.existsByNameAndSurnameAndIdNot("Nizami", "Gəncəvi", 1L)).thenReturn(true);

        assertThatThrownBy(() -> authorService.update(1L, request))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.AUTHOR_ALREADY_EXISTS);
        verify(authorMapper, never()).updateEntity(any(), any());
    }

    @Test
    void delete_deletesAuthor() {
        Author author = new Author();
        when(authorRepository.findByIdWithAuthorBooks(1L)).thenReturn(Optional.of(author));

        authorService.delete(1L);

        verify(authorRepository).delete(author);
    }

    @Test
    void delete_throwsWhenNotFound() {
        when(authorRepository.findByIdWithAuthorBooks(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authorService.delete(1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.AUTHOR_NOT_FOUND);
        verify(authorRepository, never()).delete(any());
    }
}
