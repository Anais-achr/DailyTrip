package com.uge.dailytrip.service;

import java.io.*;
import java.util.Objects;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/// /// /// /// /// /// /// /// /// /// /// /// /// /// /// /// /// ///
///     Classe pour une utilisation concurrente du LLM
/// /// /// /// /// /// /// /// /// /// /// /// ////// /// /// /// ///
public class ModelRequestHandler {

    private final ReentrantLock lock = new ReentrantLock();
    private final Condition available = lock.newCondition();
    private boolean isWriting = false;

    private final BufferedWriter writer;
    private final BufferedReader reader;

    public ModelRequestHandler(Process process) {
        Objects.requireNonNull(process);
        this.writer = new BufferedWriter(new OutputStreamWriter(process.getOutputStream()));
        this.reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
    }

    public String ask(String prompt) throws InterruptedException, IOException {
        Objects.requireNonNull(prompt);
        lock.lock();
        try {
            while (isWriting) { available.await(); }
            isWriting = true;
            // envoie du prompt
            writer.write(prompt);
            writer.newLine();
            writer.flush();
            // lecture
            StringBuilder response = new StringBuilder();
            String line;
            boolean start = false;
            while ((line = reader.readLine()) != null) {
                if (start && line.trim().isEmpty()) break;
                start = true;
                response.append(line).append("\n");
            }
            isWriting = false;
            available.signal();
            return response.toString().trim();
        } finally { lock.unlock(); }
    }

}

