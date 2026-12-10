package com.uge.dailytrip.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.uge.dailytrip.util.EnvironmentSetup;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/// /// /// /// /// /// /// /// /// /// /// /// /// /// /// /// /// ///
///     Service qui interroge le LLM (Llama 3.2 3B) en local
/// /// /// /// /// /// /// /// /// /// /// /// /// /// /// /// /// ///
///
/// Deux façons d'interroger le modèle :
///
/// 1. Avec llama-server (en production, dans Docker) : si la variable d'environnement
///    DAILYTRIP_LLAMA_SERVER_URL est définie (ex. http://127.0.0.1:8081), on envoie la question
///    en HTTP au serveur officiel de llama.cpp. Il garde le modèle chargé en mémoire en
///    permanence : pas de temps de chargement à chaque question, et une réponse JSON propre.
///
/// 2. Avec llama-cli (en local, par défaut) : pour chaque question, on lance llama-cli en mode
///    "single-turn" : il charge le modèle, répond à UNE question, puis s'arrête.
///
/// Pourquoi ne pas garder un seul llama-cli ouvert en mode conversation ?
/// - on ne savait pas où s'arrêtait une réponse (on coupait à la première ligne vide,
///   donc la fin d'une réponse était lue par la requête suivante : réponses décalées) ;
/// - la conversation gardait l'historique de toutes les questions : le modèle relisait
///   un contexte de plus en plus long, devenait plus lent, et était influencé par les
///   questions des autres utilisateurs.
/// Dans les deux modes, chaque question est indépendante (pas d'historique partagé).
@Service
public final class AiService {

    private static final String MODEL_FILE = "Llama-3.2-3B-Instruct-Q4_K_M.gguf";
    /// Nombre de couches du modèle sur le GPU (0 = CPU uniquement, ex. en hébergement sans GPU)
    private static final String NB_GPU_LAYER = Objects.requireNonNullElse(System.getenv("DAILYTRIP_GPU_LAYERS"), "32");
    /// Nombre de threads CPU pour le LLM (non défini = tous les coeurs). Le limiter laisse du CPU au reste de l'API.
    private static final String NB_THREADS = System.getenv("DAILYTRIP_LLM_THREADS");
    /// Temps maximum d'une génération : au-delà, llama-cli est arrêté et la requête renvoie une erreur
    private static final long TIMEOUT_SECONDS = Long.parseLong(Objects.requireNonNullElse(System.getenv("DAILYTRIP_AI_TIMEOUT_SECONDS"), "300"));
    /// Marqueur écrit par llama-cli à la fin de sa réponse
    private static final String END_OF_TEXT = "[end of text]";
    /// Adresse de llama-server (null = mode llama-cli)
    private static final String LLAMA_SERVER_URL = System.getenv("DAILYTRIP_LLAMA_SERVER_URL");

    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /// Une seule génération à la fois : le modèle utilise déjà tous les coeurs alloués,
    /// en lancer plusieurs en parallèle les ralentirait toutes. Les autres requêtes attendent leur tour
    /// (fair = true : premier arrivé, premier servi).
    private final Semaphore oneAtATime = new Semaphore(1, true);

    /// Pose une question au modèle et renvoie sa réponse (texte brut)
    public String generateResponse(String prompt) {
        Objects.requireNonNull(prompt);
        System.out.println("[AiService] -> Nouvelle requête IA");

        if (LLAMA_SERVER_URL != null) {
            // llama-server met lui-même les requêtes en file d'attente : pas besoin du sémaphore
            long start = System.currentTimeMillis();
            String answer = askLlamaServer(prompt);
            System.out.println("[AiService] -> Réponse (llama-server) obtenue en " + (System.currentTimeMillis() - start) + " ms");
            return answer;
        }

        try {
            oneAtATime.acquire();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("[AiService] -> Requête interrompue", e);
        }
        try {
            long start = System.currentTimeMillis();
            String answer = extractAnswer(runLlama(prompt), prompt);
            System.out.println("[AiService] -> Réponse obtenue en " + (System.currentTimeMillis() - start) + " ms");
            return answer;
        } finally {
            oneAtATime.release();
        }
    }

    /// Envoie la question à llama-server, avec le même format que l'API d'OpenAI
    /// (POST /v1/chat/completions), et renvoie le texte de la réponse
    private String askLlamaServer(String prompt) {
        try {
            String body = objectMapper.writeValueAsString(Map.of(
                    "messages", List.of(Map.of("role", "user", "content", prompt))
            ));
            HttpRequest request = HttpRequest.newBuilder(URI.create(LLAMA_SERVER_URL + "/v1/chat/completions"))
                    .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new RuntimeException("[AiService] -> llama-server a répondu " + response.statusCode() + " : " + response.body());
            }
            return extractServerAnswer(objectMapper.readTree(response.body()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("[AiService] -> Requête interrompue", e);
        } catch (IOException e) {
            // HttpTimeoutException est une IOException : délai dépassé ou serveur injoignable
            throw new RuntimeException("[AiService] -> Erreur de communication avec llama-server : " + e.getMessage(), e);
        }
    }

    /// Récupère le texte dans la réponse JSON de llama-server :
    /// {"choices": [{"message": {"role": "assistant", "content": "la réponse"}}], ...}
    static String extractServerAnswer(JsonNode json) {
        Objects.requireNonNull(json);
        return json.path("choices").path(0).path("message").path("content").asText("").strip();
    }

    /// Lance llama-cli pour une question et renvoie tout ce qu'il a écrit sur sa sortie standard
    private static String runLlama(String prompt) {
        File llama = EnvironmentSetup.LIB_LLAMA_DIR.resolve("llama-cli").toFile();
        File model = EnvironmentSetup.MODEL_DIR.resolve(MODEL_FILE).toFile();

        List<String> command = new ArrayList<>(List.of(
                llama.getAbsolutePath(),
                "-m", model.getAbsolutePath(),
                "--n-gpu-layers", NB_GPU_LAYER,
                "--single-turn",   // une seule question puis on quitte
                "--simple-io",     // sortie simple, adaptée à un programme qui la lit (pas un terminal)
                "-p", prompt
        ));
        if (NB_THREADS != null) {
            command.addAll(List.of("--threads", NB_THREADS));
        }

        ProcessBuilder pb = new ProcessBuilder(command);
        // stderr (messages techniques de chargement) : on le jette, sinon le buffer du pipe
        // se remplit et llama-cli se bloque en attendant qu'on le lise
        pb.redirectError(ProcessBuilder.Redirect.DISCARD);

        Process process;
        try {
            process = pb.start();
        } catch (IOException e) {
            throw new RuntimeException("[AiService] -> Impossible de lancer llama-cli : " + e.getMessage(), e);
        }

        try {
            process.getOutputStream().close(); // on n'écrit rien sur son entrée : la question est dans -p
            // On lit la sortie dans un autre thread, pour pouvoir attendre avec un délai maximum
            CompletableFuture<String> output = CompletableFuture.supplyAsync(() -> readAll(process.getInputStream()));
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                throw new RuntimeException("[AiService] -> Pas de réponse du modèle après " + TIMEOUT_SECONDS + " s");
            }
            return output.get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("[AiService] -> Requête interrompue", e);
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("[AiService] -> Erreur durant la génération : " + e.getMessage(), e);
        } finally {
            process.destroyForcibly(); // ne fait rien si le process est déjà terminé
        }
    }

    private static String readAll(InputStream in) {
        try (in) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /// Extrait la réponse du modèle de la sortie de llama-cli, qui ressemble à :
    /// <pre>
    /// user
    ///
    /// {la question}assistant
    ///
    /// {la réponse} [end of text]
    /// </pre>
    static String extractAnswer(String output, String prompt) {
        Objects.requireNonNull(output);
        Objects.requireNonNull(prompt);

        String answer = output;
        // On garde ce qui suit la question répétée par llama-cli...
        int promptIndex = answer.lastIndexOf(prompt);
        if (promptIndex >= 0) {
            answer = answer.substring(promptIndex + prompt.length());
        }
        // ...puis ce qui suit le mot "assistant" (le rôle du modèle dans la conversation)
        String trimmed = answer.stripLeading();
        if (trimmed.startsWith("assistant")) {
            answer = trimmed.substring("assistant".length());
        }
        // ...et on retire le marqueur de fin
        int end = answer.lastIndexOf(END_OF_TEXT);
        if (end >= 0) {
            answer = answer.substring(0, end);
        }
        return answer.strip();
    }

    /// permet de nettoyer une génération par l'ia du style [{...},{...}] pour n'avoir que le JSON
    public static String cleanJsonList(String response) {
        Objects.requireNonNull(response);

        var p = Pattern.compile("\\[.*?\\]", Pattern.DOTALL);
        var m = p.matcher(response);
        var json = "";
        if (m.find()) {
            json = m.group(0);
        }
        return json;
    }

    /// Permet de nettoyer une génération par l'IA du style {...} pour n'avoir que le JSON avec les accolades
    public static String cleanJsonClassic(String response) {
        Objects.requireNonNull(response);

        Pattern p = Pattern.compile("\\{.*?\\}", Pattern.DOTALL);
        var m = p.matcher(response);

        if (m.find()) {
            return m.group(0).trim(); // garde les accolades
        }
        return "";
    }
}
