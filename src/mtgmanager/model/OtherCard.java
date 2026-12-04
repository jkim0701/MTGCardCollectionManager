package mtgmanager.model;

import java.util.List;

public class OtherCard extends Card {
    private final String typeLine;

    public OtherCard(String id, String name, String setName, String manaCost,
                     int convertedManaCost, List<String> colors, String rarity,
                     double price, String oracleText, String typeLine) {
        super(id, name, setName, manaCost, convertedManaCost, colors, rarity, price, oracleText);
        this.typeLine = typeLine != null && !typeLine.isEmpty() ? typeLine : "Other";
    }

    public String getTypeLine() {
        return typeLine;
    }

    @Override
    public String getTypeName() {
        return typeLine;
    }

    @Override
    public String getTypeSpecificDetails() {
        return "Type Line:  " + typeLine;
    }
}
