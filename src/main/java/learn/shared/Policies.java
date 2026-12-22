package learn.shared;

/** Unstructured company knowledge — the "documents" for the RAG lesson. */
public final class Policies {
    private Policies() {}

    public static final String TEXT = """
            RETURNS POLICY
            Customers may return a physical book within 30 days of delivery for a full refund, provided the book is
            undamaged. Refunds are issued to the original payment method within 5 business days.
            Orders that are still PROCESSING can be cancelled free of charge at any time.

            SHIPPING POLICY
            Standard shipping takes 3 to 5 business days and is free for orders over 40 dollars.
            Express shipping takes 1 to 2 business days and costs 12 dollars.
            We currently ship only within the European Union.

            LOYALTY PROGRAMME
            Members earn 1 point per dollar spent. 100 points can be exchanged for a 5 dollar voucher.
            Points expire 12 months after they are earned.

            GIFT CARDS
            Gift cards never expire and cannot be refunded for cash.
            """;
}
