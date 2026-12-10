package com.uge.dailytrip.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// Vérifie qu'on extrait bien la réponse du modèle de la sortie brute de llama-cli
class AiServiceExtractAnswerTest {

    /// Sortie réelle de llama-cli en mode --single-turn
    @Test
    void extractsAnswerFromRealSingleTurnOutput() {
        String prompt = "Give a JSON list of 2 museums in Paris with name only";
        String output = "user\n\n" + prompt + "assistant\n\n`[\n  \"Louvre\",\n  \"Orsay\"\n]` [end of text]\n\n\n";

        assertEquals("`[\n  \"Louvre\",\n  \"Orsay\"\n]`", AiService.extractAnswer(output, prompt));
    }

    /// Les lignes vides au milieu de la réponse ne doivent plus la couper (ancien bug)
    @Test
    void keepsBlankLinesInsideTheAnswer() {
        String prompt = "List two places";
        String output = "user\n\n" + prompt + "assistant\n\nHere it is:\n\n[\"A\",\n\n\"B\"] [end of text]\n";

        assertEquals("Here it is:\n\n[\"A\",\n\n\"B\"]", AiService.extractAnswer(output, prompt));
    }

    /// Si le format change un jour, on renvoie au moins la sortie nettoyée
    @Test
    void returnsTrimmedOutputWhenFormatIsUnknown() {
        assertEquals("[1, 2]", AiService.extractAnswer("  [1, 2]  \n", "question absente"));
    }

    /// Combiné avec cleanJsonList, on récupère bien le JSON attendu par le front
    @Test
    void answerCanBeCleanedToJson() {
        String prompt = "q";
        String output = "user\n\nqassistant\n\n```json\n[{\"name\": \"Louvre\"}]\n``` [end of text]";

        assertEquals("[{\"name\": \"Louvre\"}]", AiService.cleanJsonList(AiService.extractAnswer(output, prompt)));
    }

    /// Réponse au format de llama-server (/v1/chat/completions)
    @Test
    void extractsAnswerFromLlamaServerJson() throws Exception {
        String body = "{\"choices\":[{\"index\":0,\"message\":{\"role\":\"assistant\",\"content\":\" [\\\"Louvre\\\"]\\n\"}}]}";
        var json = new ObjectMapper().readTree(body);

        assertEquals("[\"Louvre\"]", AiService.extractServerAnswer(json));
    }

    /// Réponse inattendue : on renvoie une chaîne vide (le contrôleur renvoie alors une erreur propre)
    @Test
    void returnsEmptyWhenServerJsonHasNoChoices() throws Exception {
        assertEquals("", AiService.extractServerAnswer(new ObjectMapper().readTree("{\"error\":\"oops\"}")));
    }
}
