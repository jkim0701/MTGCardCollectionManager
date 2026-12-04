package mtgmanager.model;

import java.util.List;

public class SorceryCard extends Card {
    public SorceryCard(String id, String name, String setName, String manaCost,
                       int convertedManaCost, List<String> colors, String rarity,
                       double price, String oracleText) {
        super(id, name, setName, manaCost, convertedManaCost, colors, rarity, price, oracleText);
    }

    @Override
    public String getTypeName() {
        return "Sorcery";
    }

    @Override
    public String getTypeSpecificDetails() {
        return "Timing:     Cast during main phase when stack is empty";
    }
}
