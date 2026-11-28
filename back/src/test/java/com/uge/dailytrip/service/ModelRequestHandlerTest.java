package com.uge.dailytrip.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModelRequestHandlerTest {

    private FakeProcess process;

    @AfterEach
    void tearDown() {
        if (process != null) {
            process.destroy();
        }
    }

    @Test
    void askReturnsResponseFromUnderlyingProcess() throws Exception {
        process = new FakeProcess(prompt -> "Echo:" + prompt);
        ModelRequestHandler handler = new ModelRequestHandler(process);

        String response = handler.ask("hello world");
        assertEquals("Echo:hello world", response);
    }

    @Test
    void askSerializesConcurrentRequests() throws Exception {
        process = new FakeProcess(String::toUpperCase);
        ModelRequestHandler handler = new ModelRequestHandler(process);

        ExecutorService executor = Executors.newFixedThreadPool(4);
        try {
            List<Future<String>> futures = List.of(
                    executor.submit(() -> handler.ask("a")),
                    executor.submit(() -> handler.ask("b")),
                    executor.submit(() -> handler.ask("c"))
            );
            assertEquals("A", futures.get(0).get(1, TimeUnit.SECONDS));
            assertEquals("B", futures.get(1).get(1, TimeUnit.SECONDS));
            assertEquals("C", futures.get(2).get(1, TimeUnit.SECONDS));
        } finally {
            executor.shutdownNow();
        }
    }

    private static final class FakeProcess extends Process {
        private final PipedInputStream stdinReceiver = new PipedInputStream();
        private final PipedOutputStream stdinWriter = new PipedOutputStream();
        private final PipedInputStream stdoutReader = new PipedInputStream();
        private final PipedOutputStream stdoutWriter = new PipedOutputStream();
        private final AtomicBoolean alive = new AtomicBoolean(true);
        private final Thread worker;

        FakeProcess(Function<String, String> responder) throws IOException {
            stdinWriter.connect(stdinReceiver);
            stdoutWriter.connect(stdoutReader);

            worker = Thread.startVirtualThread(() -> {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(stdinReceiver));
                     BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(stdoutWriter))) {
                    String line;
                    while (alive.get() && (line = reader.readLine()) != null) {
                        String response = responder.apply(line);
                        writer.write(response);
                        writer.newLine();
                        writer.newLine(); // signal fin de réponse
                        writer.flush();
                    }
                } catch (IOException ignored) {
                }
            });
        }

        @Override
        public OutputStream getOutputStream() {
            return stdinWriter;
        }

        @Override
        public InputStream getInputStream() {
            return stdoutReader;
        }

        @Override
        public InputStream getErrorStream() {
            return InputStream.nullInputStream();
        }

        @Override
        public int waitFor() {
            alive.set(false);
            return 0;
        }

        @Override
        public int exitValue() {
            return 0;
        }

        @Override
        public void destroy() {
            alive.set(false);
            worker.interrupt();
            try {
                stdinWriter.close();
            } catch (IOException ignored) {
            }
            try {
                stdoutWriter.close();
            } catch (IOException ignored) {
            }
        }
    }
}


