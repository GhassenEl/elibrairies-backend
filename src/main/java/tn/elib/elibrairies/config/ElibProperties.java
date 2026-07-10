package tn.elib.elibrairies.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "elib")
public record ElibProperties(
        Ai ai,
        Loan loan
) {
    public record Ai(
            String provider,
            OpenAi openai
    ) {
        public record OpenAi(String baseUrl, String apiKey, String model) {}
    }

    public record Loan(int defaultDays, int maxActiveLoans) {}
}
