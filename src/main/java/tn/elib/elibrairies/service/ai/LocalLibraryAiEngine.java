package tn.elib.elibrairies.service.ai;

import org.springframework.stereotype.Component;
import tn.elib.elibrairies.domain.Book;
import tn.elib.elibrairies.domain.Loan;
import tn.elib.elibrairies.domain.Member;
import tn.elib.elibrairies.dto.ApiDtos;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Moteur IA embarqué : similarité lexicale, scoring hybride, heuristiques métier.
 * Fonctionne sans clé API externe.
 */
@Component
public class LocalLibraryAiEngine implements LibraryAiEngine {

    @Override
    public String providerName() {
        return "local-hybrid-ai";
    }

    @Override
    public List<ApiDtos.RecommendationResponse> recommend(
            Member member, List<Book> catalog, List<Loan> history, int limit) {
        Set<Long> borrowedIds = history.stream()
                .map(l -> l.getBook().getId())
                .collect(Collectors.toSet());

        Map<String, Long> categoryFreq = history.stream()
                .map(l -> safe(l.getBook().getCategory()))
                .collect(Collectors.groupingBy(c -> c, Collectors.counting()));

        Set<String> prefs = tokenize(member.getPreferredCategories());
        Set<String> historyTags = history.stream()
                .flatMap(l -> l.getBook().getTags().stream())
                .map(String::toLowerCase)
                .collect(Collectors.toSet());

        return catalog.stream()
                .filter(b -> !borrowedIds.contains(b.getId()))
                .map(b -> {
                    double score = 0;
                    List<String> reasons = new ArrayList<>();

                    String cat = safe(b.getCategory());
                    if (categoryFreq.containsKey(cat)) {
                        score += 2.5 * categoryFreq.get(cat);
                        reasons.add("catégorie déjà appréciée (" + cat + ")");
                    }
                    if (prefs.stream().anyMatch(p -> cat.toLowerCase().contains(p) || p.contains(cat.toLowerCase()))) {
                        score += 3.0;
                        reasons.add("correspond à vos préférences");
                    }
                    long tagOverlap = b.getTags().stream()
                            .map(String::toLowerCase)
                            .filter(historyTags::contains)
                            .count();
                    if (tagOverlap > 0) {
                        score += tagOverlap * 1.4;
                        reasons.add(tagOverlap + " tag(s) en commun");
                    }
                    score += Optional.ofNullable(b.getAverageRating()).orElse(0.0) * 0.6;
                    if (b.getAvailableCopies() != null && b.getAvailableCopies() > 0) {
                        score += 0.5;
                    } else {
                        score -= 1.0;
                        reasons.add("indisponible actuellement");
                    }
                    if (reasons.isEmpty()) {
                        reasons.add("découverte catalogue");
                    }
                    return new ApiDtos.RecommendationResponse(
                            b.getId(), b.getTitle(), b.getAuthor(), b.getCategory(),
                            round(score), String.join(" · ", reasons)
                    );
                })
                .sorted(Comparator.comparingDouble(ApiDtos.RecommendationResponse::score).reversed())
                .limit(limit)
                .toList();
    }

    @Override
    public List<ApiDtos.SmartSearchHit> smartSearch(String query, List<Book> catalog, int limit) {
        Set<String> qTokens = tokenize(query);
        return catalog.stream()
                .map(b -> {
                    String blob = (b.getTitle() + " " + b.getAuthor() + " " + safe(b.getDescription())
                            + " " + safe(b.getCategory()) + " " + String.join(" ", b.getTags())).toLowerCase();
                    double score = 0;
                    for (String t : qTokens) {
                        if (blob.contains(t)) score += 1.0;
                        if (safe(b.getTitle()).toLowerCase().contains(t)) score += 1.5;
                        if (safe(b.getAuthor()).toLowerCase().contains(t)) score += 1.2;
                    }
                    // bonus similarité Jaccard simple
                    Set<String> bookTokens = tokenize(blob);
                    score += jaccard(qTokens, bookTokens) * 4.0;
                    String snippet = truncate(safe(b.getDescription()), 160);
                    return new ApiDtos.SmartSearchHit(
                            b.getId(), b.getTitle(), b.getAuthor(), b.getCategory(),
                            round(score), snippet
                    );
                })
                .filter(h -> h.relevance() > 0)
                .sorted(Comparator.comparingDouble(ApiDtos.SmartSearchHit::relevance).reversed())
                .limit(limit)
                .toList();
    }

    @Override
    public ApiDtos.BookSummaryResponse summarize(Book book) {
        String desc = safe(book.getDescription());
        String summary;
        if (desc.length() < 40) {
            summary = "« " + book.getTitle() + " » de " + book.getAuthor()
                    + " explore le thème « " + safe(book.getCategory())
                    + " ». Ouvrage recommandé pour un public "
                    + (book.getTags().contains("jeunesse") ? "jeune" : "général") + ".";
        } else {
            summary = truncate(desc, 280);
            if (desc.length() > 280) {
                summary += " … L’ouvrage approfondit " + safe(book.getCategory()).toLowerCase()
                        + " avec un style accessible.";
            }
        }
        List<String> themes = new ArrayList<>();
        themes.add(safe(book.getCategory()));
        book.getTags().stream().limit(4).forEach(themes::add);
        if (themes.size() < 3) {
            themes.add("lecture immersive");
            themes.add("culture générale");
        }
        int words = Math.max(desc.split("\\s+").length * 40, 180);
        String readingTime = Math.max(2, words / 200) + "–" + Math.max(3, words / 150) + " h";
        return new ApiDtos.BookSummaryResponse(
                book.getId(), book.getTitle(), summary, themes.stream().distinct().limit(5).toList(),
                readingTime, providerName()
        );
    }

    @Override
    public ApiDtos.ChatResponse chat(String message, Member member, Book focusedBook, List<Book> catalog) {
        String lower = message.toLowerCase();
        List<String> actions = new ArrayList<>();
        List<ApiDtos.RecommendationResponse> related = List.of();

        String answer;
        if (lower.contains("recommande") || lower.contains("conseil") || lower.contains("suggestion")) {
            related = recommend(member, catalog, List.of(), 3);
            answer = "Voici 3 suggestions personnalisées pour "
                    + (member != null ? member.getFullName() : "vous")
                    + " selon vos goûts (" + (member != null ? safe(member.getPreferredCategories()) : "général") + ").";
            actions.add("Voir les recommandations");
            actions.add("Lancer un parcours de lecture");
        } else if (lower.contains("disponible") || lower.contains("emprunt")) {
            long available = catalog.stream().filter(b -> b.getAvailableCopies() != null && b.getAvailableCopies() > 0).count();
            answer = "Le catalogue compte " + catalog.size() + " ouvrages, dont " + available
                    + " actuellement disponibles à l’emprunt (durée standard 21 jours).";
            actions.add("Créer un emprunt");
            actions.add("Recherche intelligente");
        } else if (focusedBook != null || lower.contains("résumé") || lower.contains("resume")) {
            Book book = focusedBook != null ? focusedBook : catalog.stream().findFirst().orElse(null);
            if (book == null) {
                answer = "Aucun livre ciblé. Précisez un titre ou un bookId.";
            } else {
                var s = summarize(book);
                answer = "Résumé IA de « " + book.getTitle() + " » : " + s.summary();
                actions.add("Auto-tagger ce livre");
                actions.add("Recommander des similaires");
            }
        } else if (lower.contains("retard") || lower.contains("overdue") || lower.contains("risque")) {
            answer = "Le module IA de risque de retard analyse l’historique d’emprunts, "
                    + "la proximité de l’échéance et le comportement passé du membre.";
            actions.add("Analyser les prêts actifs");
        } else {
            answer = "Je suis l’assistant E-Librairies. Je peux recommander des livres, "
                    + "résumer un ouvrage, rechercher sémantiquement, estimer un risque de retard "
                    + "ou construire un parcours de lecture. Posez votre question.";
            actions.addAll(List.of("Recommandations", "Recherche IA", "Parcours lecture"));
            related = recommend(member != null ? member : dummyMember(), catalog, List.of(), 2);
        }

        return new ApiDtos.ChatResponse(answer, actions, related, providerName());
    }

    @Override
    public ApiDtos.AutoTagResponse autoTag(Book book) {
        Set<String> tags = new LinkedHashSet<>();
        String blob = (book.getTitle() + " " + safe(book.getDescription()) + " " + safe(book.getCategory())).toLowerCase();

        Map<String, List<String>> rules = Map.of(
                "science", List.of("science", "physique", "biologie", "espace", "ia", "intelligence"),
                "histoire", List.of("histoire", "guerre", "empire", "révolution", "antique"),
                "fiction", List.of("roman", "fiction", "aventure", "mystère", "thriller"),
                "philosophie", List.of("philosophie", "éthique", "pensée", "existence"),
                "jeunesse", List.of("enfant", "jeunesse", "conte", "adolescent"),
                "technologie", List.of("technologie", "numérique", "logiciel", "data", "cloud")
        );

        String categorySuggestion = safe(book.getCategory());
        for (var e : rules.entrySet()) {
            if (e.getValue().stream().anyMatch(blob::contains)) {
                tags.add(e.getKey());
                if (categorySuggestion.isBlank() || "Général".equalsIgnoreCase(categorySuggestion)) {
                    categorySuggestion = capitalize(e.getKey());
                }
            }
        }
        if (book.getPublicationYear() != null && book.getPublicationYear() < 1950) {
            tags.add("classique");
        }
        if (Optional.ofNullable(book.getAverageRating()).orElse(0.0) >= 4.5) {
            tags.add("coup-de-coeur");
        }
        if (tags.isEmpty()) {
            tags.add("général");
            tags.add("catalogue");
        }
        return new ApiDtos.AutoTagResponse(book.getId(), tags, categorySuggestion, providerName());
    }

    @Override
    public ApiDtos.OverdueRiskResponse overdueRisk(Loan loan, List<Loan> memberHistory) {
        long pastOverdue = memberHistory.stream()
                .filter(l -> l.getStatus() == Loan.Status.OVERDUE
                        || (l.getReturnedAt() != null && l.getDueAt() != null && l.getReturnedAt().isAfter(l.getDueAt())))
                .count();
        long daysToDue = ChronoUnit.DAYS.between(LocalDate.now(), loan.getDueAt());
        double score = 0.15;
        score += Math.min(0.45, pastOverdue * 0.15);
        if (daysToDue <= 0) score += 0.4;
        else if (daysToDue <= 3) score += 0.25;
        else if (daysToDue <= 7) score += 0.1;
        score = Math.min(0.99, score);

        String level = score >= 0.7 ? "ÉLEVÉ" : score >= 0.4 ? "MOYEN" : "FAIBLE";
        String explanation = "Historique retards=" + pastOverdue
                + ", jours avant échéance=" + daysToDue
                + ", score calibré sur comportement d’emprunt.";

        return new ApiDtos.OverdueRiskResponse(
                loan.getId(),
                loan.getMember().getId(),
                loan.getMember().getFullName(),
                loan.getBook().getTitle(),
                round(score),
                level,
                explanation
        );
    }

    @Override
    public ApiDtos.ReadingPathResponse readingPath(Member member, List<Book> catalog, List<Loan> history) {
        var steps = recommend(member, catalog, history, 4);
        String title = "Parcours « " + safe(member.getPreferredCategories()) + " » — 4 étapes";
        String rationale = "Enchaînement progressif basé sur vos préférences ("
                + member.getReadingLevel() + "), vos emprunts passés et la disponibilité du stock.";
        return new ApiDtos.ReadingPathResponse(member.getId(), title, rationale, steps);
    }

    private static Member dummyMember() {
        Member m = new Member();
        m.setFullName("Lecteur");
        m.setPreferredCategories("Fiction");
        m.setReadingLevel("intermédiaire");
        return m;
    }

    private static Set<String> tokenize(String text) {
        if (text == null || text.isBlank()) return Set.of();
        return Arrays.stream(text.toLowerCase()
                        .replaceAll("[^\\p{L}\\p{N}\\s]", " ")
                        .split("\\s+"))
                .filter(t -> t.length() > 2)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static double jaccard(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0;
        Set<String> inter = new HashSet<>(a);
        inter.retainAll(b);
        Set<String> uni = new HashSet<>(a);
        uni.addAll(b);
        return (double) inter.size() / uni.size();
    }

    private static String safe(String s) { return s == null ? "" : s; }

    private static String truncate(String s, int n) {
        if (s.length() <= n) return s;
        return s.substring(0, n).trim() + "…";
    }

    private static double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static String capitalize(String s) {
        if (s == null || s.isBlank()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
