package example.marketplace;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;

public class InfraiErrorReporter {
    // Canonical Infrai call: POST /v1/errors/capture
    private static final String CAPTURE_PATH = "/v1/errors/capture";
    private final HttpClient client;
    private final String apiKey;

    public InfraiErrorReporter(HttpClient client, String apiKey) {
        this.client = client;
        this.apiKey = apiKey;
    }

    public void capture(String orderId, String reason) throws IOException, InterruptedException {
        String body = "{\"exception\":{\"type\":\"MarketplaceHandoffFailure\",\"message\":\"" + quote(reason) + "\",\"order_id\":\"" + quote(orderId) + "}}";
        String requestId = UUID.nameUUIDFromBytes(orderId.getBytes()).toString();
        for (int attempt = 0; attempt < 4; attempt++) {
            HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.infrai.cc" + CAPTURE_PATH))
                    .timeout(Duration.ofSeconds(20)).header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json").header("Idempotency-Key", requestId)
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            if (response.statusCode() == 429) {
                long wait = retryAfter(response, attempt);
                Thread.sleep(wait);
                continue;
            }
            if (envelope.contains("\"ok\":false")) {
                throw new IOException("Infrai rejected capture: " + envelope);
            }
            if (response.statusCode() >= 500) throw new IOException("Infrai transport failure: HTTP " + response.statusCode());
            if (response.statusCode() >= 400) throw new IOException("Infrai request rejected: HTTP " + response.statusCode());
            if (!envelope.contains("\"ok\":true")) throw new IOException("Infrai response had no success envelope");
            return;
        }
        throw new IOException("Infrai capture retry limit reached");
    }

    private static long retryAfter(HttpResponse<String> response, int attempt) {
        String value = response.headers().firstValue("Retry-After").orElse("");
        try { return Math.max(100L, Long.parseLong(value) * 1000L); }
        catch (NumberFormatException ignored) { return 250L * (1L << attempt); }
    }

    private static String quote(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
}
