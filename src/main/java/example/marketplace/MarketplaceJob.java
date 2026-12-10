package example.marketplace;

import java.io.IOException;
import java.net.http.HttpClient;

public final class MarketplaceJob {
    public record SellerAsset(String assetId, String sellerId) {}
    public record BuyerUpdate(String buyerId, boolean accepted) {}
    public record OrderHandoff(String orderId, String state) {}
    public record Decision(OrderHandoff handoff, String alert) {}

    private final InfraiErrorReporter reporter;

    public MarketplaceJob(InfraiErrorReporter reporter) { this.reporter = reporter; }

    public Decision settle(String orderId, SellerAsset asset, BuyerUpdate update) throws IOException, InterruptedException {
        if (!update.accepted()) {
            reporter.capture(orderId, "buyer update rejected");
            return new Decision(new OrderHandoff(orderId, "HANDOFF_PENDING"), "buyer update rejected");
        }
        return new Decision(new OrderHandoff(orderId, "HANDED_OFF"), "");
    }

    public static MarketplaceJob live() {
        String key = System.getenv("INFRAI_API_KEY");
        if (key == null || key.isBlank()) throw new IllegalStateException("INFRAI_API_KEY is required");
        return new MarketplaceJob(new InfraiErrorReporter(HttpClient.newHttpClient(), key));
    }
}
