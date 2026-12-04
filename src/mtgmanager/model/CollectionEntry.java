package mtgmanager.model;

public class CollectionEntry {
    private final Card card;
    private int quantity;

    public CollectionEntry(Card card, int quantity) {
        if (card == null) {
            throw new IllegalArgumentException("Card cannot be null.");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }
        this.card = card;
        this.quantity = quantity;
    }

    public Card getCard() {
        return card;
    }

    public int getQuantity() {
        return quantity;
    }

    public void addQuantity(int n) {
        if (n <= 0) {
            throw new IllegalArgumentException("Quantity to add must be positive.");
        }
        this.quantity += n;
    }

    public int removeQuantity(int n) {
        if (n <= 0) {
            throw new IllegalArgumentException("Quantity to remove must be positive.");
        }
        this.quantity = Math.max(0, this.quantity - n);
        return this.quantity;
    }

    public double getSubtotalValue() {
        return card.getPrice() * quantity;
    }
}
