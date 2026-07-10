package tn.elib.elibrairies.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.elib.elibrairies.domain.Book;

import java.util.List;

public interface BookRepository extends JpaRepository<Book, Long> {

    List<Book> findByCategoryIgnoreCase(String category);

    @Query("""
        select b from Book b
        where lower(b.title) like lower(concat('%', :q, '%'))
           or lower(b.author) like lower(concat('%', :q, '%'))
           or lower(b.description) like lower(concat('%', :q, '%'))
           or lower(b.category) like lower(concat('%', :q, '%'))
        """)
    List<Book> search(@Param("q") String q);

    List<Book> findTop10ByOrderByAverageRatingDesc();
}
