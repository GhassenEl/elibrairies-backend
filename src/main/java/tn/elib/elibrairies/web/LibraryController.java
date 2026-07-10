package tn.elib.elibrairies.web;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import tn.elib.elibrairies.dto.ApiDtos;
import tn.elib.elibrairies.service.LibraryService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class LibraryController {

    private final LibraryService service;

    public LibraryController(LibraryService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "service", "elibrairies-backend",
                "aiProvider", service.aiProvider()
        );
    }

    @GetMapping("/books")
    public List<ApiDtos.BookResponse> books() {
        return service.listBooks();
    }

    @GetMapping("/books/{id}")
    public ApiDtos.BookResponse book(@PathVariable Long id) {
        return service.getBook(id);
    }

    @PostMapping("/books")
    public ApiDtos.BookResponse createBook(@Valid @RequestBody ApiDtos.BookRequest req) {
        return service.createBook(req);
    }

    @GetMapping("/members")
    public List<ApiDtos.MemberResponse> members() {
        return service.listMembers();
    }

    @PostMapping("/members")
    public ApiDtos.MemberResponse createMember(@Valid @RequestBody ApiDtos.MemberRequest req) {
        return service.createMember(req);
    }

    @GetMapping("/loans")
    public List<ApiDtos.LoanResponse> loans() {
        return service.listLoans();
    }

    @PostMapping("/loans")
    public ApiDtos.LoanResponse borrow(@Valid @RequestBody ApiDtos.LoanRequest req) {
        return service.borrow(req);
    }

    @PostMapping("/loans/{id}/return")
    public ApiDtos.LoanResponse returnLoan(@PathVariable Long id) {
        return service.returnLoan(id);
    }

    @PostMapping("/reviews")
    public ApiDtos.BookResponse review(@Valid @RequestBody ApiDtos.ReviewRequest req) {
        return service.addReview(req);
    }

    // ——— Endpoints IA avancés ———

    @GetMapping("/ai/recommendations/{memberId}")
    public List<ApiDtos.RecommendationResponse> recommendations(
            @PathVariable Long memberId,
            @RequestParam(defaultValue = "5") int limit
    ) {
        return service.recommend(memberId, limit);
    }

    @GetMapping("/ai/search")
    public List<ApiDtos.SmartSearchHit> smartSearch(
            @RequestParam String q,
            @RequestParam(defaultValue = "8") int limit
    ) {
        return service.smartSearch(q, limit);
    }

    @GetMapping("/ai/books/{bookId}/summary")
    public ApiDtos.BookSummaryResponse summary(@PathVariable Long bookId) {
        return service.summarize(bookId);
    }

    @PostMapping("/ai/chat")
    public ApiDtos.ChatResponse chat(@Valid @RequestBody ApiDtos.ChatRequest req) {
        return service.chat(req);
    }

    @PostMapping("/ai/books/{bookId}/auto-tag")
    public ApiDtos.AutoTagResponse autoTag(@PathVariable Long bookId) {
        return service.autoTag(bookId);
    }

    @GetMapping("/ai/overdue-risks")
    public List<ApiDtos.OverdueRiskResponse> overdueRisks() {
        return service.overdueRisks();
    }

    @GetMapping("/ai/reading-path/{memberId}")
    public ApiDtos.ReadingPathResponse readingPath(@PathVariable Long memberId) {
        return service.readingPath(memberId);
    }
}
