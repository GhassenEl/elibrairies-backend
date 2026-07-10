package tn.elib.elibrairies.service.ai;

import tn.elib.elibrairies.domain.Book;
import tn.elib.elibrairies.domain.Loan;
import tn.elib.elibrairies.domain.Member;
import tn.elib.elibrairies.dto.ApiDtos;

import java.util.List;
import java.util.Set;

public interface LibraryAiEngine {

    String providerName();

    List<ApiDtos.RecommendationResponse> recommend(Member member, List<Book> catalog, List<Loan> history, int limit);

    List<ApiDtos.SmartSearchHit> smartSearch(String query, List<Book> catalog, int limit);

    ApiDtos.BookSummaryResponse summarize(Book book);

    ApiDtos.ChatResponse chat(String message, Member member, Book focusedBook, List<Book> catalog);

    ApiDtos.AutoTagResponse autoTag(Book book);

    ApiDtos.OverdueRiskResponse overdueRisk(Loan loan, List<Loan> memberHistory);

    ApiDtos.ReadingPathResponse readingPath(Member member, List<Book> catalog, List<Loan> history);
}
