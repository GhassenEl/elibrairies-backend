package tn.elib.elibrairies.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.elib.elibrairies.config.ElibProperties;
import tn.elib.elibrairies.domain.Book;
import tn.elib.elibrairies.domain.Loan;
import tn.elib.elibrairies.domain.Member;
import tn.elib.elibrairies.domain.Review;
import tn.elib.elibrairies.dto.ApiDtos;
import tn.elib.elibrairies.repository.BookRepository;
import tn.elib.elibrairies.repository.LoanRepository;
import tn.elib.elibrairies.repository.MemberRepository;
import tn.elib.elibrairies.repository.ReviewRepository;
import tn.elib.elibrairies.service.ai.LibraryAiEngine;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class LibraryService {

    private final BookRepository bookRepository;
    private final MemberRepository memberRepository;
    private final LoanRepository loanRepository;
    private final ReviewRepository reviewRepository;
    private final LibraryAiEngine aiEngine;
    private final ElibProperties props;

    public LibraryService(
            BookRepository bookRepository,
            MemberRepository memberRepository,
            LoanRepository loanRepository,
            ReviewRepository reviewRepository,
            LibraryAiEngine aiEngine,
            ElibProperties props
    ) {
        this.bookRepository = bookRepository;
        this.memberRepository = memberRepository;
        this.loanRepository = loanRepository;
        this.reviewRepository = reviewRepository;
        this.aiEngine = aiEngine;
        this.props = props;
    }

    public List<ApiDtos.BookResponse> listBooks() {
        return bookRepository.findAll().stream().map(this::toBook).toList();
    }

    public ApiDtos.BookResponse getBook(Long id) {
        return toBook(requireBook(id));
    }

    @Transactional
    public ApiDtos.BookResponse createBook(ApiDtos.BookRequest req) {
        Book b = new Book();
        applyBook(b, req);
        if (b.getAvailableCopies() == null) b.setAvailableCopies(b.getTotalCopies());
        b.setEmbeddingText(buildEmbedding(b));
        return toBook(bookRepository.save(b));
    }

    public List<ApiDtos.MemberResponse> listMembers() {
        return memberRepository.findAll().stream().map(this::toMember).toList();
    }

    @Transactional
    public ApiDtos.MemberResponse createMember(ApiDtos.MemberRequest req) {
        memberRepository.findByEmailIgnoreCase(req.email()).ifPresent(m -> {
            throw new IllegalStateException("Email déjà utilisé: " + req.email());
        });
        Member m = new Member();
        m.setFullName(req.fullName());
        m.setEmail(req.email());
        m.setPreferredCategories(req.preferredCategories());
        if (req.readingLevel() != null) m.setReadingLevel(req.readingLevel());
        return toMember(memberRepository.save(m));
    }

    @Transactional
    public ApiDtos.LoanResponse borrow(ApiDtos.LoanRequest req) {
        Book book = requireBook(req.bookId());
        Member member = requireMember(req.memberId());
        long active = loanRepository.countByMemberIdAndStatus(member.getId(), Loan.Status.ACTIVE);
        if (active >= props.loan().maxActiveLoans()) {
            throw new IllegalStateException("Limite d’emprunts actifs atteinte (" + props.loan().maxActiveLoans() + ")");
        }
        if (book.getAvailableCopies() == null || book.getAvailableCopies() <= 0) {
            throw new IllegalStateException("Aucun exemplaire disponible pour « " + book.getTitle() + " »");
        }
        int days = req.days() != null ? req.days() : props.loan().defaultDays();
        Loan loan = new Loan();
        loan.setBook(book);
        loan.setMember(member);
        loan.setBorrowedAt(LocalDate.now());
        loan.setDueAt(LocalDate.now().plusDays(days));
        loan.setStatus(Loan.Status.ACTIVE);
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        bookRepository.save(book);
        return toLoan(loanRepository.save(loan));
    }

    @Transactional
    public ApiDtos.LoanResponse returnLoan(Long loanId) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new IllegalArgumentException("Emprunt introuvable: " + loanId));
        if (loan.getStatus() == Loan.Status.RETURNED) {
            throw new IllegalStateException("Emprunt déjà rendu");
        }
        loan.setReturnedAt(LocalDate.now());
        loan.setStatus(Loan.Status.RETURNED);
        Book book = loan.getBook();
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        bookRepository.save(book);
        return toLoan(loanRepository.save(loan));
    }

    public List<ApiDtos.LoanResponse> listLoans() {
        refreshOverdueStatuses();
        return loanRepository.findAll().stream().map(this::toLoan).toList();
    }

    @Transactional
    public ApiDtos.BookResponse addReview(ApiDtos.ReviewRequest req) {
        Book book = requireBook(req.bookId());
        Member member = requireMember(req.memberId());
        Review review = new Review();
        review.setBook(book);
        review.setMember(member);
        review.setRating(req.rating());
        review.setComment(req.comment());
        reviewRepository.save(review);
        List<Review> all = reviewRepository.findByBookId(book.getId());
        double avg = all.stream().mapToInt(Review::getRating).average().orElse(0);
        book.setAverageRating(Math.round(avg * 10.0) / 10.0);
        return toBook(bookRepository.save(book));
    }

    // ——— IA ———

    public List<ApiDtos.RecommendationResponse> recommend(Long memberId, int limit) {
        Member member = requireMember(memberId);
        return aiEngine.recommend(member, bookRepository.findAll(), loanRepository.findByMemberId(memberId), limit);
    }

    public List<ApiDtos.SmartSearchHit> smartSearch(String q, int limit) {
        if (q == null || q.isBlank()) throw new IllegalArgumentException("Query requise");
        return aiEngine.smartSearch(q, bookRepository.findAll(), limit);
    }

    public ApiDtos.BookSummaryResponse summarize(Long bookId) {
        return aiEngine.summarize(requireBook(bookId));
    }

    public ApiDtos.ChatResponse chat(ApiDtos.ChatRequest req) {
        Member member = req.memberId() != null ? requireMember(req.memberId()) : null;
        Book book = req.bookId() != null ? requireBook(req.bookId()) : null;
        if (member == null) {
            member = new Member();
            member.setFullName("Visiteur");
            member.setPreferredCategories("Fiction");
            member.setReadingLevel("intermédiaire");
        }
        return aiEngine.chat(req.message(), member, book, bookRepository.findAll());
    }

    @Transactional
    public ApiDtos.AutoTagResponse autoTag(Long bookId) {
        Book book = requireBook(bookId);
        ApiDtos.AutoTagResponse result = aiEngine.autoTag(book);
        Set<String> tags = new HashSet<>(book.getTags());
        tags.addAll(result.tags());
        book.setTags(tags);
        if (book.getCategory() == null || book.getCategory().isBlank() || "Général".equalsIgnoreCase(book.getCategory())) {
            book.setCategory(result.categorySuggestion());
        }
        book.setEmbeddingText(buildEmbedding(book));
        bookRepository.save(book);
        return result;
    }

    public List<ApiDtos.OverdueRiskResponse> overdueRisks() {
        refreshOverdueStatuses();
        return loanRepository.findByStatus(Loan.Status.ACTIVE).stream()
                .map(loan -> aiEngine.overdueRisk(loan, loanRepository.findByMemberId(loan.getMember().getId())))
                .sorted((a, b) -> Double.compare(b.riskScore(), a.riskScore()))
                .toList();
    }

    public ApiDtos.ReadingPathResponse readingPath(Long memberId) {
        Member member = requireMember(memberId);
        return aiEngine.readingPath(member, bookRepository.findAll(), loanRepository.findByMemberId(memberId));
    }

    public String aiProvider() {
        return aiEngine.providerName();
    }

    @Transactional
    protected void refreshOverdueStatuses() {
        LocalDate today = LocalDate.now();
        for (Loan loan : loanRepository.findByStatus(Loan.Status.ACTIVE)) {
            if (loan.getDueAt() != null && loan.getDueAt().isBefore(today)) {
                loan.setStatus(Loan.Status.OVERDUE);
                loanRepository.save(loan);
            }
        }
    }

    private Book requireBook(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Livre introuvable: " + id));
    }

    private Member requireMember(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Membre introuvable: " + id));
    }

    private void applyBook(Book b, ApiDtos.BookRequest req) {
        b.setTitle(req.title());
        b.setAuthor(req.author());
        b.setIsbn(req.isbn());
        b.setDescription(req.description());
        b.setCategory(req.category() != null ? req.category() : "Général");
        b.setLanguage(req.language() != null ? req.language() : "fr");
        b.setPublicationYear(req.publicationYear());
        int copies = req.totalCopies() != null ? req.totalCopies() : 1;
        b.setTotalCopies(copies);
        b.setAvailableCopies(copies);
        if (req.tags() != null) b.setTags(new HashSet<>(req.tags()));
    }

    private String buildEmbedding(Book b) {
        return String.join(" ",
                b.getTitle(),
                b.getAuthor(),
                b.getCategory() == null ? "" : b.getCategory(),
                b.getDescription() == null ? "" : b.getDescription(),
                String.join(" ", b.getTags())
        );
    }

    private ApiDtos.BookResponse toBook(Book b) {
        return new ApiDtos.BookResponse(
                b.getId(), b.getTitle(), b.getAuthor(), b.getIsbn(), b.getDescription(),
                b.getCategory(), b.getLanguage(), b.getPublicationYear(),
                b.getTotalCopies(), b.getAvailableCopies(), b.getAverageRating(), b.getTags()
        );
    }

    private ApiDtos.MemberResponse toMember(Member m) {
        return new ApiDtos.MemberResponse(
                m.getId(), m.getFullName(), m.getEmail(), m.getPreferredCategories(), m.getReadingLevel()
        );
    }

    private ApiDtos.LoanResponse toLoan(Loan l) {
        return new ApiDtos.LoanResponse(
                l.getId(),
                l.getBook().getId(),
                l.getBook().getTitle(),
                l.getMember().getId(),
                l.getMember().getFullName(),
                l.getBorrowedAt(),
                l.getDueAt(),
                l.getReturnedAt(),
                l.getStatus().name()
        );
    }
}
