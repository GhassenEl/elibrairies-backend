package tn.elib.elibrairies.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.elib.elibrairies.domain.Loan;

import java.util.List;

public interface LoanRepository extends JpaRepository<Loan, Long> {
    List<Loan> findByMemberId(Long memberId);
    List<Loan> findByMemberIdAndStatus(Long memberId, Loan.Status status);
    long countByMemberIdAndStatus(Long memberId, Loan.Status status);
    List<Loan> findByStatus(Loan.Status status);
}
