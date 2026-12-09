package com.uge.dailytrip.service;

import com.uge.dailytrip.util.EnvironmentSetup;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;

import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Pattern;

@Service
public final class AiService {

    /// Nombre de couches du modèle sur le GPU (0 = CPU uniquement, ex. en hébergement sans GPU)
    private static final String NB_GPU_LAYER = Objects.requireNonNullElse(System.getenv("DAILYTRIP_GPU_LAYERS"), "32");
    /// Nombre de threads CPU pour le LLM (non défini = tous les coeurs). Le limiter laisse du CPU au reste de l'API.
    private static final String NB_THREADS = System.getenv("DAILYTRIP_LLM_THREADS");
    /// Temps maximum d'une génération : au-delà, le process llama est relancé pour ne pas bloquer les requêtes suivantes
    private static final long TIMEOUT_SECONDS = Long.parseLong(Objects.requireNonNullElse(System.getenv("DAILYTRIP_AI_TIMEOUT_SECONDS"), "300"));
    private static final boolean DEBUG = false;
    private volatile Process process;
    private ExecutorService logExecutor;
    private volatile ModelRequestHandler modelRequestHandler;

    private final ReentrantLock lock = new ReentrantLock();

    public AiService() {
        super();
        lock.lock();
        try {
            initialisation();
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            lock.unlock();
        }
    }

    private void initialisation() throws IOException {
        lock.lock();
        try {
            // Création du process
            File llama = EnvironmentSetup.LIB_LLAMA_DIR.resolve("llama-cli").toFile();
            File model = EnvironmentSetup.MODEL_DIR.resolve("Llama-3.2-3B-Instruct-Q4_K_M.gguf").toFile();

            List<String> command = new ArrayList<>(List.of(
                    llama.getAbsolutePath(),
                    "-m", model.getAbsolutePath(),
                    "--n-gpu-layers", NB_GPU_LAYER
            ));
            if (NB_THREADS != null) {
                command.addAll(List.of("--threads", NB_THREADS));
            }
            ProcessBuilder pb = new ProcessBuilder(command);

            pb.redirectErrorStream(false);
            // stderr non lu hors DEBUG : on le jette, sinon le buffer du pipe se remplit et llama-cli se bloque
            if (!DEBUG) {
                pb.redirectError(ProcessBuilder.Redirect.DISCARD);
            }
            process = pb.start();

            // DEBUG
            // Thread pour afficher les logs stderr
            if (DEBUG) {
                logExecutor = Executors.newSingleThreadExecutor();
                logExecutor.submit(() -> {
                    try (BufferedReader errReader = new BufferedReader(
                            new InputStreamReader(process.getErrorStream()))) {
                        String line;
                        while ((line = errReader.readLine()) != null) {
                            System.out.println("[DEBUG-IA] " + line);
                        }
                    } catch (IOException e) {
                        System.err.println("[DEBUG-IA-ERROR] Error reading stderr: " + e.getMessage());
                    }
                });
            }
            System.out.println("[AiService] -> initialisation donne");
            modelRequestHandler = new ModelRequestHandler(process);
        } finally {
            lock.unlock();
        }
    }

    /// pas de lock pour avoir plusieurs requête
    public String generateResponse(String prompt) {
        Objects.requireNonNull(prompt);

        System.out.print("[AiService] -> Nouveau thread de requête Ai.");


        CompletableFuture<String> futureResponse = new CompletableFuture<>();
        ModelRequestHandler handler = modelRequestHandler;

        Thread.startVirtualThread(() -> {
            try {
                long startClock = System.currentTimeMillis();
                futureResponse.complete(handler.ask(prompt)); // bloque uniquement dans le handler
                long end = System.currentTimeMillis();
                System.out.println("[AiService][Thread " + Thread.currentThread().threadId() + "]-> Réponse obtenue en " + (end - startClock) + " ms");
            } catch (Exception e) {
                futureResponse.completeExceptionally(e);
            }
        });

        try {
            return futureResponse.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            restart(handler);
            throw new RuntimeException("[AiService] -> Pas de réponse du modèle après " + TIMEOUT_SECONDS + " s, modèle relancé", e);
        } catch (Exception e) {
            throw new RuntimeException("[AiService] -> Erreur durant generateResponse : " + e.getMessage(), e);
        }
    }

    /// Relance le process llama si le handler bloqué est toujours celui en service
    /// (évite de relancer plusieurs fois quand plusieurs requêtes expirent en même temps)
    private void restart(ModelRequestHandler blockedHandler) {
        lock.lock();
        try {
            if (modelRequestHandler != blockedHandler) {
                return;
            }
            System.out.println("[AiService] -> délai dépassé, relance du modèle");
            process.destroyForcibly();
            initialisation();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            lock.unlock();
        }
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


    @PreDestroy
    public void close() {
        if (process != null) {
            process.destroy();
        }
        if (logExecutor != null) {
            logExecutor.shutdown();
        }
        System.out.println("[AiService] -> fermeture terminé");
    }
}
