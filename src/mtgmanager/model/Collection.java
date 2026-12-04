package mtgmanager.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class Collection {
    private final List<CollectionEntry> entries;

    public Collection() {
        this.entries = new ArrayList<>();
    }

    public void addCard(Card card, int qty) {
        if (card == null || qty <= 0) {
            throw new IllegalArgumentException("Invalid card or quantity.");
        }
        for (CollectionEntry entry : entries) {
            Card existing = entry.getCard();
            boolean sameId = !card.getId().isEmpty() && card.getId().equalsIgnoreCase(existing.getId());
            boolean sameNameAndSet = card.getName().equalsIgnoreCase(existing.getName())
                    && card.getSetName().equalsIgnoreCase(existing.getSetName());
            if (sameId || sameNameAndSet) {
                entry.addQuantity(qty);
                return;
            }
        }
        entries.add(new CollectionEntry(card, qty));
    }

    public boolean removeCard(String name, int qty) {
        if (name == null || name.trim().isEmpty() || qty <= 0) {
            return false;
        }
        String target = name.trim();
        for (int i = 0; i < entries.size(); i++) {
            CollectionEntry entry = entries.get(i);
            if (entry.getCard().getName().equalsIgnoreCase(target)) {
                int remaining = entry.removeQuantity(qty);
                if (remaining == 0) {
                    entries.remove(i);
                }
                return true;
            }
        }
        return false;
    }

    public List<CollectionEntry> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public int getTotalCardCount() {
        int total = 0;
        for (CollectionEntry entry : entries) {
            total += entry.getQuantity();
        }
        return total;
    }

    public double getTotalValue() {
        double total = 0.0;
        for (CollectionEntry entry : entries) {
            total += entry.getSubtotalValue();
        }
        return total;
    }

    public Map<Integer, Integer> getManaCurve() {
        Map<Integer, Integer> curve = new TreeMap<>();
        for (CollectionEntry entry : entries) {
            Card c = entry.getCard();
            if ("Land".equalsIgnoreCase(c.getTypeName())) {
                continue;
            }
            int cmc = c.getConvertedManaCost();
            curve.put(cmc, curve.getOrDefault(cmc, 0) + entry.getQuantity());
        }
        return curve;
    }

    public Map<String, Integer> getColorDistribution() {
        Map<String, Integer> dist = new LinkedHashMap<>();
        String[] categories = {"White", "Blue", "Black", "Red", "Green", "Multicolor", "Colorless"};
        for (String cat : categories) {
            dist.put(cat, 0);
        }
        for (CollectionEntry entry : entries) {
            String cat = entry.getCard().getColorCategory();
            dist.put(cat, dist.getOrDefault(cat, 0) + entry.getQuantity());
        }
        return dist;
    }
}
