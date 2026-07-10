package tn.elib.elibrairies.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public final class ApiDtos {

    private ApiDtos() {}

    public record BookRequest(
            @NotBlank String title,
            @NotBlank String author,
            String isbn,
            String description,
            String category,
            String language,
            Integer publicationYear,
            @Min(1) Integer totalCopies,
            Set<String> tags
    ) {}

    public record BookResponse(
            Long id,
            String title,
            String author,
            String isbn,
            String description,
            String category,
            String language,
            Integer publicationYear,
            Integer totalCopies,
            Integer availableCopies,
            Double averageRating,
            Set<String> tags
    ) {}

    public record MemberRequest(
            @NotBlank String fullName,
            @Email @NotBlank String email,
            String preferredCategories,
            String readingLevel
    ) {}

    public record MemberResponse(
            Long id,
            String fullName,
            String email,
            String preferredCategories,
            String readingLevel
    ) {}

    public record LoanRequest(
            @NotNull Long bookId,
            @NotNull Long memberId,
            Integer days
    ) {}

    public record LoanResponse(
            Long id,
            Long bookId,
            String bookTitle,
            Long memberId,
            String memberName,
            LocalDate borrowedAt,
            LocalDate dueAt,
            LocalDate returnedAt,
            String status
    ) {}

    public record ReviewRequest(
            @NotNull Long bookId,
            @NotNull Long memberId,
            @Min(1) @Max(5) int rating,
            String comment
    ) {}

    public record RecommendationResponse(
            Long bookId,
            String title,
            String author,
            String category,
            double score,
            String reason
    ) {}

    public record SmartSearchHit(
            Long bookId,
            String title,
            String author,
            String category,
            double relevance,
            String snippet
    ) {}

    public record BookSummaryResponse(
            Long bookId,
            String title,
            String summary,
            List<String> keyThemes,
            String readingTimeEstimate,
            String provider
    ) {}

    public record ChatRequest(
            @NotBlank String message,
            Long memberId,
            Long bookId
    ) {}

    public record ChatResponse(
            String answer,
            List<String> suggestedActions,
            List<RecommendationResponse> relatedBooks,
            String provider
    ) {}

    public record AutoTagResponse(
            Long bookId,
            Set<String> tags,
            String categorySuggestion,
            String provider
    ) {}

    public record OverdueRiskResponse(
            Long loanId,
            Long memberId,
            String memberName,
            String bookTitle,
            double riskScore,
            String riskLevel,
            String explanation
    ) {}

    public record ReadingPathResponse(
            Long memberId,
            String title,
            String rationale,
            List<RecommendationResponse> steps
    ) {}

    public record ApiError(String message, String path, int status) {}
}
