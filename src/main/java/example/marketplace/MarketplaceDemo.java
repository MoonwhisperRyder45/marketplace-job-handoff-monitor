package example.marketplace;

public final class MarketplaceDemo {
    public static void main(String[] args) throws Exception {
        MarketplaceJob job = MarketplaceJob.live();
        MarketplaceJob.Decision decision = job.settle("order-1001", new MarketplaceJob.SellerAsset("asset-77", "seller-4"), new MarketplaceJob.BuyerUpdate("buyer-9", false));
        System.out.println("ALERT order=" + decision.handoff().orderId() + " reason=" + decision.alert());
    }
}
