package tn.elib.elibrairies.service.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tn.elib.elibrairies.config.ElibProperties;
import tn.elib.elibrairies.domain.Book;
import tn.elib.elibrairies.domain.Loan;
import tn.elib.elibrairies.domain.Member;
import tn.elib.elibrairies.dto.ApiDtos;

import java.util.List;
import java.util.Map;

/**
 * Fournisseur optionnel compatible OpenAI.
 * Si l’appel échoue ou si la clé est absente, bascule sur le moteur local.
 */
@Component
@ConditionalOnProperty(name = "elib.ai.provider", havingValue = "openai")
public class OpenAiLibraryAiEngine implements LibraryAiEngine {

    private final ElibProperties props;
    private final RestClient restClient;
    private final LocalLibraryAiEngine fallback;

    public OpenAiLibraryAiEngine(ElibProperties props, RestClient.Builder builder, LocalLibraryAiEngine fallback) {
        this.props = props;
        this.fallback = fallback;
        this.restClient = builder.baseUrl(props.ai().openai().baseUrl()).build();
    }

    @Override
    public String providerName() {
        return "openai+" + props.ai().openai().model();
    }

    @Override
    public List<ApiDtos.RecommendationResponse> recommend(Member member, List<Book> catalog, List<Loan> history, int limit) {
        return fallback.recommend(member, catalog, history, limit);
    }

    @Override
    public List<ApiDtos.SmartSearchHit> smartSearch(String query, List<Book> catalog, int limit) {
        return fallback.smartSearch(query, catalog, limit);
    }

    @Override
    public ApiDtos.BookSummaryResponse summarize(Book book) {
        String prompt = "Résume en français (120 mots max) le livre « " + book.getTitle()
                + " » de " + book.getAuthor() + ". Description: " + book.getDescription();
        String text = chatCompletion(prompt);
        if (text == null) return fallback.summarize(book);
        var base = fallback.summarize(book);
        return new ApiDtos.BookSummaryResponse(
                book.getId(), book.getTitle(), text, base.keyThemes(), base.readingTimeEstimate(), providerName()
        );
    }

    @Override
    public ApiDtos.ChatResponse chat(String message, Member member, Book focusedBook, List<Book> catalog) {
        String prompt = "Tu es l’assistant d’une e-librairie. Réponds en français, concis. Question: " + message;
        String text = chatCompletion(prompt);
        if (text == null) return fallback.chat(message, member, focusedBook, catalog);
        var local = fallback.chat(message, member, focusedBook, catalog);
        return new ApiDtos.ChatResponse(text, local.suggestedActions(), local.relatedBooks(), providerName());
    }

    @Override
    public ApiDtos.AutoTagResponse autoTag(Book book) {
        return fallback.autoTag(book);
    }

    @Override
    public ApiDtos.OverdueRiskResponse overdueRisk(Loan loan, List<Loan> memberHistory) {
        return fallback.overdueRisk(loan, memberHistory);
    }

    @Override
    public ApiDtos.ReadingPathResponse readingPath(Member member, List<Book> catalog, List<Loan> history) {
        return fallback.readingPath(member, catalog, history);
    }

    @SuppressWarnings("unchecked")
    private String chatCompletion(String userPrompt) {
        String apiKey = props.ai().openai().apiKey();
        if (apiKey == null || apiKey.isBlank()) return null;
        try {
            Map<String, Object> body = Map.of(
                    "model", props.ai().openai().model(),
                    "messages", List.of(
                            Map.of("role", "system", "content", "Assistant bibliothèque francophone."),
                            Map.of("role", "user", "content", userPrompt)
                    ),
                    "temperature", 0.4
            );
            Map<String, Object> response = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + apiKey)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            if (response == null) return null;
            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            if (choices == null || choices.isEmpty()) return null;
            Map<String, Object> message = (Map<String, Object>) choices.getFirst().get("message");
            return message == null ? null : String.valueOf(message.get("content"));
        } catch (Exception ex) {
            return null;
        }
    }
}
