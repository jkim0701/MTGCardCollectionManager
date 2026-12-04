package mtgmanager.model;

import java.util.List;

public class InstantCard extends Card {
    public InstantCard(String id, String name, String setName, String manaCost,
                       int convertedManaCost, List<String> colors, String rarity,
                       double price, String oracleText) {
        super(id, name, setName, manaCost, convertedManaCost, colors, rarity, price, oracleText);
    }

    @Override
    public String getTypeName() {
        return "Instant";
    }

    @Override
    public String getTypeSpecificDetails() {
        return "Timing:     Cast at instant speed";
    }
}
