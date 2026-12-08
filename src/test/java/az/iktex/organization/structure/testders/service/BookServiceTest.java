package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.entity.Author;
import az.iktex.organization.structure.testders.entity.AuthorBook;
import az.iktex.organization.structure.testders.entity.Book;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.BookMapper;
import az.iktex.organization.structure.testders.repository.AuthorBookRepository;
import az.iktex.organization.structure.testders.repository.AuthorRepository;
import az.iktex.organization.structure.testders.repository.BookRepository;
import az.iktex.organization.structure.testders.request.BookRequest;
import az.iktex.organization.structure.testders.response.BookResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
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
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;
    @Mock
    private AuthorRepository authorRepository;
    @Mock
    private AuthorBookRepository authorBookRepository;
    @Mock
    private BookMapper bookMapper;

    @InjectMocks
    private BookService bookService;

    private final BookRequest request = new BookRequest("Xəmsə", new BigDecimal("25.00"), 300);
    private final BookResponse response = mock(BookResponse.class);

    @Test
    void create_savesNewBook() {
        Book book = new Book();
        when(bookRepository.existsByTitle("Xəmsə")).thenReturn(false);
        when(bookMapper.toEntity(request)).thenReturn(book);
        when(bookRepository.save(book)).thenReturn(book);
        when(bookMapper.toResponse(book)).thenReturn(response);

        assertThat(bookService.create(request)).isSameAs(response);
    }

    @Test
    void create_throwsWhenTitleExists() {
        when(bookRepository.existsByTitle("Xəmsə")).thenReturn(true);

        assertThatThrownBy(() -> bookService.create(request))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.BOOK_ALREADY_EXISTS);
        verify(bookRepository, never()).save(any());
    }

    @Test
    void getById_returnsBookWithAuthors() {
        Book book = new Book();
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.of(book));
        when(bookMapper.toDetailResponse(book)).thenReturn(response);

        assertThat(bookService.getById(1L)).isSameAs(response);
    }

    @Test
    void getById_throwsWhenNotFound() {
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.getById(1L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.BOOK_NOT_FOUND);
    }

    @Test
    void getAll_withoutTitle_returnsAll() {
        List<Book> books = List.of(new Book());
        List<BookResponse> responses = List.of(response);
        when(bookRepository.findAll()).thenReturn(books);
        when(bookMapper.toResponseList(books)).thenReturn(responses);

        assertThat(bookService.getAll(null)).isSameAs(responses);
        verify(bookRepository, never()).findAllByTitleContainingIgnoreCase(any());
    }

    @Test
    void getAll_withTitle_searchesByTitle() {
        List<Book> books = List.of(new Book());
        List<BookResponse> responses = List.of(response);
        when(bookRepository.findAllByTitleContainingIgnoreCase("xəm")).thenReturn(books);
        when(bookMapper.toResponseList(books)).thenReturn(responses);

        assertThat(bookService.getAll("xəm")).isSameAs(responses);
        verify(bookRepository, never()).findAll();
    }

    @Test
    void getCheaperThan_returnsBooks() {
        BigDecimal price = new BigDecimal("30");
        List<Book> books = List.of(new Book());
        List<BookResponse> responses = List.of(response);
        when(bookRepository.findAllByPriceLessThanEqualOrderByPriceAsc(price)).thenReturn(books);
        when(bookMapper.toResponseList(books)).thenReturn(responses);

        assertThat(bookService.getCheaperThan(price)).isSameAs(responses);
    }

    @Test
    void update_updatesBook() {
        Book book = new Book();
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(bookRepository.existsByTitleAndIdNot("Xəmsə", 1L)).thenReturn(false);
        when(bookMapper.toResponse(book)).thenReturn(response);

        assertThat(bookService.update(1L, request)).isSameAs(response);
        verify(bookMapper).updateEntity(request, book);
    }

    @Test
    void update_throwsWhenNotFound() {
        when(bookRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.update(1L, request))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.BOOK_NOT_FOUND);
    }

    @Test
    void update_throwsWhenTitleUsedByAnotherBook() {
        when(bookRepository.findById(1L)).thenReturn(Optional.of(new Book()));
        when(bookRepository.existsByTitleAndIdNot("Xəmsə", 1L)).thenReturn(true);

        assertThatThrownBy(() -> bookService.update(1L, request))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.BOOK_ALREADY_EXISTS);
        verify(bookMapper, never()).updateEntity(any(), any());
    }

    @Test
    void delete_deletesBook() {
        Book book = new Book();
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.of(book));

        bookService.delete(1L);

        verify(bookRepository).delete(book);
    }

    @Test
    void addAuthor_linksAuthorToBook() {
        Book book = new Book();
        Author author = new Author();
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.of(book));
        when(authorRepository.findById(2L)).thenReturn(Optional.of(author));
        when(authorBookRepository.existsByAuthorIdAndBookId(2L, 1L)).thenReturn(false);
        when(bookMapper.toDetailResponse(book)).thenReturn(response);

        assertThat(bookService.addAuthor(1L, 2L)).isSameAs(response);

        ArgumentCaptor<AuthorBook> captor = ArgumentCaptor.forClass(AuthorBook.class);
        verify(authorBookRepository).save(captor.capture());
        assertThat(captor.getValue().getAuthor()).isSameAs(author);
        assertThat(captor.getValue().getBook()).isSameAs(book);
        assertThat(book.getAuthorBooks()).containsExactly(captor.getValue());
    }

    @Test
    void addAuthor_throwsWhenAuthorNotFound() {
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.of(new Book()));
        when(authorRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.addAuthor(1L, 2L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.AUTHOR_NOT_FOUND);
    }

    @Test
    void addAuthor_throwsWhenAlreadyLinked() {
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.of(new Book()));
        when(authorRepository.findById(2L)).thenReturn(Optional.of(new Author()));
        when(authorBookRepository.existsByAuthorIdAndBookId(2L, 1L)).thenReturn(true);

        assertThatThrownBy(() -> bookService.addAuthor(1L, 2L))
                .isInstanceOf(AlreadyExistsException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.BOOK_AUTHOR_ALREADY_LINKED);
        verify(authorBookRepository, never()).save(any());
    }

    @Test
    void removeAuthor_deletesLink() {
        when(authorBookRepository.deleteByAuthorIdAndBookId(2L, 1L)).thenReturn(1);

        bookService.removeAuthor(1L, 2L);

        verify(authorBookRepository).deleteByAuthorIdAndBookId(2L, 1L);
    }

    @Test
    void removeAuthor_throwsWhenNotLinked() {
        when(authorBookRepository.deleteByAuthorIdAndBookId(2L, 1L)).thenReturn(0);

        assertThatThrownBy(() -> bookService.removeAuthor(1L, 2L))
                .isInstanceOf(NotFoundException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.BOOK_AUTHOR_NOT_LINKED);
    }
}
