package org.example.network;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class SimpleHttpFetcher {
    public static String fetchText(String url, int timeoutSeconds) throws IOException, InterruptedException {
        Duration timeout = Duration.ofSeconds(timeoutSeconds);
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(timeout).build()) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(timeout).GET().build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int code = response.statusCode();
            return code >= 200 && code < 300 ? response.body() : null;
        }
    }

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/ok", ex -> {
            byte[] data = "Привет, HTTP!".getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(200, data.length);
            try (var out = ex.getResponseBody()) {
                out.write(data);
            }
        });
        server.createContext("/missing", ex -> {
            ex.sendResponseHeaders(404, -1);
            ex.close();
        });
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            System.out.println("200 -> " + fetchText(base + "/ok", 3));
            System.out.println("404 -> " + fetchText(base + "/missing", 3));
        } finally {
            server.stop(0);
        }
    }
}
