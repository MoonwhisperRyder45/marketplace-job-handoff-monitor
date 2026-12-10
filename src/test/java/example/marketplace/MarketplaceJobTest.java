package example.marketplace;

import java.net.http.HttpClient;

public final class MarketplaceJobTest {
    public static void main(String[] args) throws Exception {
        MarketplaceJob job = new MarketplaceJob(new InfraiErrorReporter(HttpClient.newHttpClient(), "test-key") {
            @Override public void capture(String orderId, String reason) { }
        });
        MarketplaceJob.Decision result = job.settle("order-1001", new MarketplaceJob.SellerAsset("asset-77", "seller-4"), new MarketplaceJob.BuyerUpdate("buyer-9", false));
        if (!"HANDOFF_PENDING".equals(result.handoff().state())) throw new AssertionError(result);
        if (!"buyer update rejected".equals(result.alert())) throw new AssertionError(result);
        System.out.println("PASS pending handoff is alerted");
    }
}
