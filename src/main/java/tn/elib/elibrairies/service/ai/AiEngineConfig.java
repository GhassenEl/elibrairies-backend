package tn.elib.elibrairies.service.ai;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class AiEngineConfig {

    /**
     * Sélectionne le moteur OpenAI s’il est actif, sinon le moteur local.
     */
    @Bean
    @Primary
    public LibraryAiEngine libraryAiEngine(
            LocalLibraryAiEngine local,
            @Autowired(required = false) OpenAiLibraryAiEngine openAi
    ) {
        return openAi != null ? openAi : local;
    }
}
