package tn.elib.elibrairies.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.elib.elibrairies.domain.Review;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByBookId(Long bookId);
    List<Review> findByMemberId(Long memberId);
}
