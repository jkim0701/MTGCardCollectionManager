package mtgmanager.model;

import java.util.List;

public class CreatureCard extends Card {
    private final String power;
    private final String toughness;
    private final String creatureTypes;

    public CreatureCard(String id, String name, String setName, String manaCost,
                        int convertedManaCost, List<String> colors, String rarity,
                        double price, String oracleText,
                        String power, String toughness, String creatureTypes) {
        super(id, name, setName, manaCost, convertedManaCost, colors, rarity, price, oracleText);
        this.power = power != null ? power : "?";
        this.toughness = toughness != null ? toughness : "?";
        this.creatureTypes = creatureTypes != null ? creatureTypes : "";
    }

    public String getPower() {
        return power;
    }

    public String getToughness() {
        return toughness;
    }

    public String getCreatureTypes() {
        return creatureTypes;
    }

    @Override
    public String getTypeName() {
        return "Creature";
    }

    @Override
    public String getTypeSpecificDetails() {
        String subtypePart = creatureTypes.isEmpty() ? "" : " (" + creatureTypes + ")";
        return "Stats:      " + power + "/" + toughness + subtypePart;
    }
}
