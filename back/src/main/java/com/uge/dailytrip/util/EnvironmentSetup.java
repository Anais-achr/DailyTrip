package com.uge.dailytrip.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

public final class EnvironmentSetup {

    /// dossier des fichiers persistants
    public static final Path DAILYTRIP_HOME = Paths.get(System.getProperty("user.home"), ".dailytrip");

    /// dossier du llm
    public static final Path MODEL_DIR = DAILYTRIP_HOME.resolve("models");

    ///  dossier de la bd
    public static final Path DB_DIR = DAILYTRIP_HOME.resolve("db");

    ///  dossier le la lib llama
    public static final Path LIB_LLAMA_DIR = DAILYTRIP_HOME.resolve("lib-llama");

    private static final String[] LIB_LLAMA_FILES = {
            "llama-cli",
            "libllama.so",
            "libggml.so",
            "libggml-base.so",
            "libggml-cpu.so",
            "libggml-vulkan.so"
    };

    private static final String MODEL_LINK = "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf?download=true";

    public static void setupAll() throws IOException {
        libllamaSetup();
        downloadModel();
        dataBaseSetup();
    }

    /// Permet de télécharger le modèle si il n'est pas présent sur l'odinateur
    /// il va être dans {user.home}.daylitrip.models
    public static void downloadModel() throws IOException {
        Files.createDirectories(MODEL_DIR);
        Path modelPath = MODEL_DIR.resolve("Llama-3.2-3B-Instruct-Q4_K_M.gguf");

        if (Files.exists(modelPath)) {
            System.out.println("[EnvironmentSetup] LLM Done");
            return;
        }

        System.out.println("[EnvironmentSetup] Modèle non trouvé. Téléchargement depuis Hugging Face...");

        var url = URI.create(MODEL_LINK).toURL();
        var connection = (HttpURLConnection) url.openConnection();
        connection.setRequestProperty("User-Agent", "Java downloader");
        connection.connect();

        if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
            throw new IOException("Erreur lors du téléchargement du modèle : " + connection.getResponseMessage());
        }

        try (InputStream in = connection.getInputStream()) {
            Files.copy(in, modelPath, StandardCopyOption.REPLACE_EXISTING);
        }

        System.out.println("[EnvironmentSetup] Modèle téléchargé avec succès \n[EnvironmentSetup] LLM Done");
    }

    /// Permet mettre en place les fichiers de la lib llama
    public static void libllamaSetup() throws IOException {
        Files.createDirectories(LIB_LLAMA_DIR);

        for (String fileName : LIB_LLAMA_FILES) {
            Path targetFile = LIB_LLAMA_DIR.resolve(fileName);
            if (Files.exists(targetFile)) continue;

            System.out.println("[Lib-llama] fichiers manquants : " + fileName + " extraction du fichier");
            String resourcePath = "/lib-llama/" + fileName; // fichier dans le jar

            try (InputStream in = EnvironmentSetup.class.getResourceAsStream(resourcePath)) {
                if (in == null) throw new IOException("[ERROR] Ressource introuvable dans le JAR : " + resourcePath);
                Files.copy(in, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }
            if (fileName.equals("llama-cli")) { // Permissions d'exécution juste pour llama-cli
                if (!targetFile.toFile().setExecutable(true))
                    System.err.println("[WARN] Impossible de rendre exécutable : " + targetFile);
            }
        }
        System.out.println("[EnvironmentSetup] Lib-llama Done");
    }


    /// Initialisation de la base de donnée dans le dossier {user.home}.daylitrip.db
    public static void dataBaseSetup() throws IOException {
        Files.createDirectories(DB_DIR);
        Path dbFile = DB_DIR.resolve("dailytrip.mv.db");

        if (Files.exists(dbFile) && Files.size(dbFile) > 100L * 1024 * 1024) {
            System.out.println("[EnvironmentSetup] DataBase Done");
            return;
        }
        dataSqlExists(); // setup du fichier d'insertion
        System.out.println("[EnvironmentSetup] Base de données vide, insertion des données en cours...");

        String url = "jdbc:h2:file:" + DB_DIR.resolve("dailytrip");
        try {
            Class.forName("org.h2.Driver");

            try (var conn = DriverManager.getConnection(url, "sa", "");
                 var stmt = conn.createStatement()) {

                // on ignore les erreurs
                stmt.execute("SET IGNORECASE TRUE");
                stmt.execute("SET MODE LEGACY");
                executeScriptIgnoringErrors(stmt, "db/schema.sql");
                executeScriptFromDisk(stmt, DB_DIR.resolve("data.sql"));

                // écriture sur disque
                stmt.execute("SHUTDOWN COMPACT");
            }
        } catch (Exception e) {
            throw new IOException(e);
        }
        System.out.println("[EnvironmentSetup] Fin de l'insertion des données \n[EnvironmentSetup] DataBase Done");
    }

    /// check si data.sql existe
    private static void dataSqlExists() throws IOException {
        Path dataSqlFile = DB_DIR.resolve("data.sql");
        if (Files.exists(dataSqlFile)) return;

        System.out.println("[EnvironmentSetup] data.sql absent → décompression du ZIP en cours...");
        String zipResourcePath = "/db/data.zip";
        InputStream zipIs = EnvironmentSetup.class.getResourceAsStream(zipResourcePath);
        if (zipIs == null) throw new IOException("[ERROR] data.sql.zip introuvable dans le JAR !");

        Path tempZip = Files.createTempFile("dailytrip-data-", ".zip"); // copie temporaire pour FileSystem
        tempZip.toFile().deleteOnExit();
        try (zipIs) {
            Files.copy(zipIs, tempZip, StandardCopyOption.REPLACE_EXISTING);
        }

        try (var zipFs = FileSystems.newFileSystem(tempZip, (ClassLoader) null)) {
            Path sourceSql = Files.walk(zipFs.getPath("/"))
                    .filter(p -> p.getFileName() != null && p.getFileName().toString().endsWith(".sql"))
                    .findFirst()
                    .orElseThrow(() -> new IOException("Aucun fichier .sql trouvé dans data.zip ! Vérifie le contenu du ZIP."));

            Files.copy(sourceSql, dataSqlFile, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("[EnvironmentSetup] data.sql décompressé");
        } finally {
            Files.deleteIfExists(tempZip);
        }
    }

    private static void executeScriptIgnoringErrors(Statement stmt, String resourcePath) throws Exception {
        Objects.requireNonNull(stmt);
        Objects.requireNonNull(resourcePath);
        try (var stream = EnvironmentSetup.class.getClassLoader().getResourceAsStream(resourcePath)) {
            assert stream != null;
            try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {

                StringBuilder current = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("--") || line.startsWith("//")) {
                        continue;
                    }

                    current.append(line).append(" ");

                    if (line.endsWith(";")) {
                        String sql = current.toString().replaceAll(";$", "").trim();
                        if (!sql.isEmpty()) {
                            try {
                                stmt.execute(sql);
                            } catch (SQLException e) {
                                System.err.println("IGNORÉ (SQL invalide mais on continue) : " + sql.substring(0, Math.min(80, sql.length())) + "...");
                            }
                        }
                        current = new StringBuilder();
                    }
                }
            }
        }
    }


    private static void executeScriptFromDisk(Statement stmt, Path sqlFile) throws Exception {
        Objects.requireNonNull(stmt);
        Objects.requireNonNull(sqlFile);
        System.out.println("[EnvironmentSetup] Exécution de " + sqlFile.getFileName());

        try (var reader = Files.newBufferedReader(sqlFile, StandardCharsets.UTF_8)) {
            StringBuilder current = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("--") || line.startsWith("//")) continue;

                current.append(line).append(" ");
                if (line.endsWith(";")) {
                    String sql = current.toString().replaceAll(";$", "").trim();
                    if (!sql.isEmpty()) {
                        try {
                            stmt.execute(sql);
                        } catch (SQLException ignored) {
                        }
                    }
                    current = new StringBuilder();
                }
            }
        }
    }
}
