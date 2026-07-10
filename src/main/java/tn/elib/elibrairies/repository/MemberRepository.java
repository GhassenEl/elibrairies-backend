package tn.elib.elibrairies.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.elib.elibrairies.domain.Member;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {
    Optional<Member> findByEmailIgnoreCase(String email);
}
