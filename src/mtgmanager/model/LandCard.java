package mtgmanager.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LandCard extends Card {
    private final List<String> producedColors;

    public LandCard(String id, String name, String setName, String manaCost,
                    int convertedManaCost, List<String> colors, String rarity,
                    double price, String oracleText, List<String> producedColors) {
        super(id, name, setName, manaCost, convertedManaCost, colors, rarity, price, oracleText);
        this.producedColors = producedColors != null ? new ArrayList<>(producedColors) : new ArrayList<>();
    }

    public List<String> getProducedColors() {
        return Collections.unmodifiableList(producedColors);
    }

    @Override
    public String getTypeName() {
        return "Land";
    }

    @Override
    public String getTypeSpecificDetails() {
        if (producedColors.isEmpty()) {
            return "Produces:   Colorless / Utility";
        }
        return "Produces:   " + String.join(", ", producedColors);
    }
}
