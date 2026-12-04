package mtgmanager.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Abstract base class representing a Magic: The Gathering card.
 * Encapsulates common attributes shared across all card types and defines
 * polymorphic behavior for type-specific details.
 */
public abstract class Card {
    private final String id;
    private final String name;
    private final String setName;
    private final String manaCost;
    private final int convertedManaCost;
    private final List<String> colors;
    private final String rarity;
    private final double price;
    private final String oracleText;

    protected Card(String id, String name, String setName, String manaCost,
                   int convertedManaCost, List<String> colors, String rarity,
                   double price, String oracleText) {
        this.id = id != null ? id : "";
        this.name = name != null ? name : "Unknown";
        this.setName = setName != null ? setName : "Unknown Set";
        this.manaCost = manaCost != null ? manaCost : "";
        this.convertedManaCost = Math.max(0, convertedManaCost);
        this.colors = colors != null ? new ArrayList<>(colors) : new ArrayList<>();
        this.rarity = rarity != null ? rarity : "common";
        this.price = Math.max(0.0, price);
        this.oracleText = oracleText != null ? oracleText : "";
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSetName() {
        return setName;
    }

    public String getManaCost() {
        return manaCost;
    }

    public int getConvertedManaCost() {
        return convertedManaCost;
    }

    public List<String> getColors() {
        return Collections.unmodifiableList(colors);
    }

    public String getRarity() {
        return rarity;
    }

    public double getPrice() {
        return price;
    }

    public String getOracleText() {
        return oracleText;
    }

    public String getColorCategory() {
        if (colors.isEmpty()) {
            return "Colorless";
        }
        if (colors.size() > 1) {
            return "Multicolor";
        }
        switch (colors.get(0).toUpperCase()) {
            case "W":
                return "White";
            case "U":
                return "Blue";
            case "B":
                return "Black";
            case "R":
                return "Red";
            case "G":
                return "Green";
            default:
                return "Colorless";
        }
    }

    public abstract String getTypeName();

    public abstract String getTypeSpecificDetails();

    public String toSummaryString() {
        String costDisplay = manaCost.isEmpty() ? "-" : manaCost;
        String priceDisplay = price > 0.0 ? String.format("$%.2f", price) : "N/A";
        return String.format("%s | Set: %s | Cost: %s | Type: %s | Rarity: %s | Price: %s",
                name, setName, costDisplay, getTypeName(), capitalize(rarity), priceDisplay);
    }

    public String toDetailedString() {
        StringBuilder sb = new StringBuilder();
        sb.append("========================================\n");
        sb.append("Name:       ").append(name).append("\n");
        sb.append("Set:        ").append(setName).append("\n");
        sb.append("Type:       ").append(getTypeName()).append("\n");
        sb.append("Mana Cost:  ").append(manaCost.isEmpty() ? "None" : manaCost)
          .append(" (CMC: ").append(convertedManaCost).append(")\n");
        sb.append("Color:      ").append(getColorCategory())
          .append(colors.isEmpty() ? "" : " " + colors).append("\n");
        sb.append("Rarity:     ").append(capitalize(rarity)).append("\n");
        sb.append("Price:      ").append(price > 0.0 ? String.format("$%.2f", price) : "N/A").append("\n");
        String extra = getTypeSpecificDetails();
        if (!extra.isEmpty()) {
            sb.append(extra).append("\n");
        }
        sb.append("Oracle Text:\n").append(oracleText.isEmpty() ? "  (No rules text)" : "  " + oracleText.replace("\n", "\n  ")).append("\n");
        sb.append("========================================");
        return sb.toString();
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) {
            return "";
        }
        return Character.toUpperCase(str.charAt(0)) + str.substring(1).toLowerCase();
    }
}
