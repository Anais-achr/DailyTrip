package com.uge.dailytrip.service;

import com.uge.dailytrip.util.EnvironmentSetup;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;

import java.io.*;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Pattern;

@Service
public final class AiService {

    private static final String NB_GPU_LAYER = "32";
    private static final boolean DEBUG = false;
    private Process process;
    private ExecutorService logExecutor;
    private ModelRequestHandler modelRequestHandler;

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

            ProcessBuilder pb = new ProcessBuilder(
                    llama.getAbsolutePath(),
                    "-m", model.getAbsolutePath(),
                    "--n-gpu-layers", NB_GPU_LAYER
            );

            pb.redirectErrorStream(false);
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

        Thread.startVirtualThread(() -> {
            try {
                long startClock = System.currentTimeMillis();
                futureResponse.complete(modelRequestHandler.ask(prompt)); // bloque uniquement dans le handler
                long end = System.currentTimeMillis();
                System.out.println("[AiService][Thread " + Thread.currentThread().threadId() + "]-> Réponse obtenue en " + (end - startClock) + " ms");
            } catch (Exception e) {
                futureResponse.completeExceptionally(e);
            }
        });

        try {
            return futureResponse.get();
        } catch (Exception e) {
            throw new RuntimeException("[AiService] -> Erreur durant generateResponse : " + e.getMessage(), e);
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
