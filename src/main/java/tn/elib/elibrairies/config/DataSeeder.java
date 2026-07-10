package tn.elib.elibrairies.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tn.elib.elibrairies.domain.Book;
import tn.elib.elibrairies.domain.Loan;
import tn.elib.elibrairies.domain.Member;
import tn.elib.elibrairies.repository.BookRepository;
import tn.elib.elibrairies.repository.LoanRepository;
import tn.elib.elibrairies.repository.MemberRepository;

import java.time.LocalDate;
import java.util.Set;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedLibrary(BookRepository books, MemberRepository members, LoanRepository loans) {
        return args -> {
            if (books.count() > 0) return;

            Book b1 = book("Le Petit Prince", "Antoine de Saint-Exupéry",
                    "Conte philosophique sur l’amitié, l’essentiel et le regard de l’enfance.",
                    "Fiction", 1943, Set.of("classique", "philosophie", "jeunesse"), 4.8, 5);
            Book b2 = book("Sapiens", "Yuval Noah Harari",
                    "Histoire de l’humanité : cognition, agriculture, science et empires.",
                    "Histoire", 2011, Set.of("histoire", "science", "société"), 4.6, 3);
            Book b3 = book("Clean Code", "Robert C. Martin",
                    "Pratiques pour écrire un code lisible, testable et maintenable.",
                    "Technologie", 2008, Set.of("technologie", "logiciel", "ingénierie"), 4.5, 4);
            Book b4 = book("L’Étranger", "Albert Camus",
                    "Roman existentialiste sur l’absurde et l’indifférence sociale.",
                    "Philosophie", 1942, Set.of("classique", "philosophie", "fiction"), 4.4, 2);
            Book b5 = book("Deep Learning", "Ian Goodfellow",
                    "Fondamentaux des réseaux de neurones et de l’apprentissage profond.",
                    "Science", 2016, Set.of("ia", "science", "technologie", "data"), 4.7, 2);
            Book b6 = book("Harry Potter à l’école des sorciers", "J.K. Rowling",
                    "Aventure initiatique dans un univers magique pour la jeunesse.",
                    "Jeunesse", 1997, Set.of("jeunesse", "fiction", "aventure"), 4.9, 6);
            Book b7 = book("Thinking, Fast and Slow", "Daniel Kahneman",
                    "Les deux systèmes de la pensée et les biais cognitifs.",
                    "Science", 2011, Set.of("psychologie", "science", "décision"), 4.5, 3);
            Book b8 = book("Les Misérables", "Victor Hugo",
                    "Épopée sociale sur la justice, la rédemption et le Paris du XIXe siècle.",
                    "Histoire", 1862, Set.of("classique", "histoire", "fiction"), 4.6, 2);

            books.save(b1);
            books.save(b2);
            books.save(b3);
            books.save(b4);
            books.save(b5);
            books.save(b6);
            books.save(b7);
            books.save(b8);

            Member m1 = member("Amira Ben Ali", "amira@elib.tn", "Fiction,Philosophie", "avancé");
            Member m2 = member("Youssef Trabelsi", "youssef@elib.tn", "Technologie,Science", "intermédiaire");
            Member m3 = member("Sara Mansouri", "sara@elib.tn", "Jeunesse,Fiction", "débutant");
            members.save(m1);
            members.save(m2);
            members.save(m3);

            Loan l1 = new Loan();
            l1.setBook(b1);
            l1.setMember(m1);
            l1.setBorrowedAt(LocalDate.now().minusDays(10));
            l1.setDueAt(LocalDate.now().plusDays(2));
            l1.setStatus(Loan.Status.ACTIVE);
            b1.setAvailableCopies(b1.getAvailableCopies() - 1);

            Loan l2 = new Loan();
            l2.setBook(b5);
            l2.setMember(m2);
            l2.setBorrowedAt(LocalDate.now().minusDays(25));
            l2.setDueAt(LocalDate.now().minusDays(4));
            l2.setStatus(Loan.Status.ACTIVE);
            b5.setAvailableCopies(b5.getAvailableCopies() - 1);

            books.save(b1);
            books.save(b5);
            loans.save(l1);
            loans.save(l2);
        };
    }

    private static Book book(String title, String author, String desc, String category,
                             int year, Set<String> tags, double rating, int copies) {
        Book b = new Book();
        b.setTitle(title);
        b.setAuthor(author);
        b.setDescription(desc);
        b.setCategory(category);
        b.setPublicationYear(year);
        b.setTags(tags);
        b.setAverageRating(rating);
        b.setTotalCopies(copies);
        b.setAvailableCopies(copies);
        b.setLanguage("fr");
        b.setEmbeddingText(title + " " + author + " " + category + " " + desc + " " + String.join(" ", tags));
        return b;
    }

    private static Member member(String name, String email, String prefs, String level) {
        Member m = new Member();
        m.setFullName(name);
        m.setEmail(email);
        m.setPreferredCategories(prefs);
        m.setReadingLevel(level);
        return m;
    }
}
