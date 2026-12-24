package com.activityService.service;

import com.common.data.activity.event.ActivityCreateEvent;
import com.activityService.dto.GPTResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;
import java.util.Map;

@Service
public class ActivityWebAIService {

    private static final Logger log = LoggerFactory.getLogger(ActivityWebAIService.class);
    private static final String GPT_MODEL = "gpt-4o-mini";
    @org.springframework.beans.factory.annotation.Value("${activity.external-classification:false}")
    private boolean allowExternalClassification;

    private static String localCategory(String title) {
        String text = title == null ? "" : title.toLowerCase(java.util.Locale.ITALIAN);
        if (text.matches(".*(calcio|pallavolo|nuoto|sport|palestra|corsa|bicicletta).*")) return "SPORT";
        if (text.matches(".*(studio|studiare|compiti|scuola|matematica).*")) return "STUDIO";
        if (text.matches(".*(leggere|libro|lettura).*")) return "LETTURA";
        if (text.matches(".*(disegn|pittur|musica|arte).*")) return "ARTE";
        if (text.matches(".*(giardin|innaffia).*")) return "GIARDINAGGIO";
        if (text.matches(".*(agricolt|semina|coltiv).*")) return "AGRICOLTURA";
        if (text.matches(".*(fai da te|ripara|bricolage).*")) return "FAI DA TE";
        if (text.matches(".*(gioch|gioco|scacchi).*")) return "GIOCHI";
        if (text.matches(".*(computer|informatica|programmaz|tecnologia).*")) return "TECNOLOGIA";
        return "GENERICO";
    }

    @Autowired
    @Qualifier("webClientGPT")
    private WebClient webClientGPT;

    public Mono<String> categorize(ActivityCreateEvent event) {

        if (!allowExternalClassification) return Mono.just(localCategory(event.nome()));
        String prompt = """
                Classifica l'attività in UNA SOLA categoria tra queste:
                
                SPORT
                STUDIO
                ARTE
                FAI DA TE
                GIARDINAGGIO
                AGRICOLTURA
                TECNOLOGIA
                GIOCHI
                LETTURA
                GENERICO
                
                Regole:
                - Rispondi SOLO con una parola
                - NON aggiungere testo
                - NON aggiungere punteggiatura
                - Se non sei sicuro, rispondi GENERICO
                
                Esempi:
                Basket -> SPORT
                Museo -> ARTE
                D&D -> GIOCHI
                
                Attività: %s
                """.formatted(event.nome());

        Mono<String> response = callAI(prompt);


        return response;
    }

    private Mono<String> callAI(String prompt) {

        return webClientGPT.post()
                .uri("/chat/completions")
                .bodyValue(Map.of(
                        "model", GPT_MODEL,
                        "messages", List.of(
                                Map.of("role", "user", "content", prompt)
                        )
                ))
                .retrieve()
                .bodyToMono(GPTResponse.class)
                .map(response -> response.getChoices()
                        .get(0)
                        .getMessage()
                        .getContent()
                        .trim()
                )
                .subscribeOn(Schedulers.boundedElastic())
                .doOnError(this::logOpenAiFailure);
    }

    /**
     * Log leggibile per diagnostica (mai token o header Authorization).
     */
    private void logOpenAiFailure(Throwable error) {
        log.warn("Classificazione non disponibile ({})", error.getClass().getSimpleName());
    }
}
