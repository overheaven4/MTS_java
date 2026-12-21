package org.example.network;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.List;

public class EndpointHealthChecker {
    public static void checkAll(List<String> urls, Path logFile) throws IOException, InterruptedException {
        if (logFile.getParent() != null) {
            Files.createDirectories(logFile.getParent());
        }

        Duration timeout = Duration.ofSeconds(3);
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(timeout).build();
             var writer = Files.newBufferedWriter(logFile, StandardCharsets.UTF_8,
                     StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            for (String url : urls) {
                HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(timeout).GET().build();
                String result;
                try {
                    int code = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
                    String status = code >= 200 && code < 300 ? "UP" : "DOWN";
                    result = status + " (" + code + ")";
                } catch (HttpTimeoutException e) {
                    result = "TIMEOUT";
                } catch (IOException e) {
                    result = "ERROR";
                }
                writer.write(url + " " + result);
                writer.newLine();
            }
        }
    }

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/ok", ex -> {
            ex.sendResponseHeaders(200, -1);
            ex.close();
        });
        server.createContext("/fail", ex -> {
            ex.sendResponseHeaders(503, -1);
            ex.close();
        });
        server.createContext("/slow", ex -> {
            try {
                Thread.sleep(4000);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            ex.close();
        });
        server.start();
        Path log = Path.of("logs", "health.log");
        try {
            int closedPort;
            try (ServerSocket tmp = new ServerSocket(0)) {
                closedPort = tmp.getLocalPort();
            }
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            List<String> urls = List.of(
                    base + "/ok",
                    base + "/fail",
                    base + "/slow",
                    "http://127.0.0.1:" + closedPort + "/down"
            );
            checkAll(urls, log);
            System.out.println(Files.readString(log, StandardCharsets.UTF_8));
        } finally {
            Files.deleteIfExists(log);
            server.stop(0);
        }
    }
}
