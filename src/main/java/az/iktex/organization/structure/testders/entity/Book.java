package az.iktex.organization.structure.testders.entity;

import jakarta.persistence.Cacheable;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;
import org.hibernate.annotations.Check;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// NONSTRICT_READ_WRITE: kitab nadir dəyişir, qısa müddətli köhnə məlumat qəbul ediləndir.
// Cache kilid qoymur, commit-dən sonra sadəcə həmin elementi silir (invalidate).
@Cacheable
@Cache(usage = CacheConcurrencyStrategy.NONSTRICT_READ_WRITE, region = "books")
@Entity
@Table(name = "books")
@Check(name = "chk_book_price", constraints = "price >= 0")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false, length = 150)
    private String title;

    @Column(name = "price", nullable = false, precision = 8, scale = 2)
    private BigDecimal price;

    @Column(name = "page_count", nullable = false)
    private Integer pageCount;

    // mappedBy = "book": book_id sütunu author_book cədvəlindədir, owner AuthorBook-dur.
    // cascade = ALL + orphanRemoval: kitab silinəndə yalnız onun author_book sətirləri silinir, müəlliflər qalır.
    // Collection cache: yalnız AuthorBook id-lərini saxlayır, elementlər "author-books" region-undan gəlir.
    @Cache(usage = CacheConcurrencyStrategy.READ_WRITE, region = "book-authorBooks")
    @OneToMany(mappedBy = "book", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<AuthorBook> authorBooks = new ArrayList<>();
}
