package io.joshuasalcedo.swaswa.utilities;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A transport-level health check for an HTTP page. */
public record PageStatus(int statusCode, String contentType, String title, long elapsedMillis) {
    private static final Pattern TITLE = Pattern.compile("(?is)<title\\b[^>]*>(.*?)</title\\s*>");
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NORMAL).build();

    static PageStatus check(URI uri) throws IOException, InterruptedException {
        if (!"http".equalsIgnoreCase(uri.getScheme()) && !"https".equalsIgnoreCase(uri.getScheme()))
            throw new IllegalArgumentException("page URL must use http or https");
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(15)).GET().build();
        long started = System.nanoTime();
        HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        long elapsed = Duration.ofNanos(System.nanoTime() - started).toMillis();
        Matcher matcher = TITLE.matcher(response.body());
        String title = matcher.find() ? matcher.group(1).replaceAll("<[^>]*>", "").strip() : "";
        return new PageStatus(response.statusCode(), response.headers().firstValue("content-type").orElse("unknown"), title, elapsed);
    }

    public boolean healthy() { return statusCode >= 200 && statusCode < 400; }
}
