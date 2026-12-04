package mtgmanager.storage;

import mtgmanager.model.Card;
import mtgmanager.model.Collection;
import mtgmanager.model.CollectionEntry;
import mtgmanager.model.CreatureCard;
import mtgmanager.model.InstantCard;
import mtgmanager.model.LandCard;
import mtgmanager.model.OtherCard;
import mtgmanager.model.SorceryCard;
import mtgmanager.service.JsonHelper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CollectionStorage {
    private final String filePath;

    public CollectionStorage(String filePath) {
        this.filePath = filePath;
    }

    public String getFilePath() {
        return filePath;
    }

    public void save(Collection collection) throws IOException {
        Path target = Paths.get(filePath);
        Path parent = target.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        String json = serializeCollection(collection);
        Path tempFile = Paths.get(filePath + ".tmp");
        Files.writeString(tempFile, json, StandardCharsets.UTF_8);
        Files.move(tempFile, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    @SuppressWarnings("unchecked")
    public Collection load() throws IOException {
        Path path = Paths.get(filePath);
        if (!Files.exists(path)) {
            return new Collection();
        }

        String content = Files.readString(path, StandardCharsets.UTF_8);
        if (content.trim().isEmpty()) {
            return new Collection();
        }

        try {
            Object parsed = JsonHelper.parse(content);
            if (!(parsed instanceof Map)) {
                throw new IOException("Root JSON element is not an object.");
            }
            Map<String, Object> root = (Map<String, Object>) parsed;
            Object entriesObj = root.get("entries");
            if (!(entriesObj instanceof List)) {
                throw new IOException("Missing or invalid 'entries' array in save file.");
            }

            Collection collection = new Collection();
            for (Object item : (List<Object>) entriesObj) {
                if (!(item instanceof Map)) {
                    throw new IOException("Malformed entry object in save file.");
                }
                Map<String, Object> entryMap = (Map<String, Object>) item;
                int qty = ((Number) entryMap.get("quantity")).intValue();
                Map<String, Object> cardMap = (Map<String, Object>) entryMap.get("card");
                Card card = deserializeCard(cardMap);
                collection.addCard(card, qty);
            }
            return collection;
        } catch (Exception e) {
            throw new IOException("Collection file '" + filePath + "' is malformed or unreadable: " + e.getMessage(), e);
        }
    }

    private String serializeCollection(Collection collection) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"entries\": [\n");
        List<CollectionEntry> entries = collection.getEntries();
        for (int i = 0; i < entries.size(); i++) {
            CollectionEntry entry = entries.get(i);
            Card c = entry.getCard();
            sb.append("    {\n");
            sb.append("      \"quantity\": ").append(entry.getQuantity()).append(",\n");
            sb.append("      \"card\": {\n");
            sb.append("        \"cardClass\": \"").append(JsonHelper.escapeJson(c.getClass().getSimpleName())).append("\",\n");
            sb.append("        \"id\": \"").append(JsonHelper.escapeJson(c.getId())).append("\",\n");
            sb.append("        \"name\": \"").append(JsonHelper.escapeJson(c.getName())).append("\",\n");
            sb.append("        \"setName\": \"").append(JsonHelper.escapeJson(c.getSetName())).append("\",\n");
            sb.append("        \"manaCost\": \"").append(JsonHelper.escapeJson(c.getManaCost())).append("\",\n");
            sb.append("        \"convertedManaCost\": ").append(c.getConvertedManaCost()).append(",\n");
            sb.append("        \"colors\": ").append(serializeStringList(c.getColors())).append(",\n");
            sb.append("        \"rarity\": \"").append(JsonHelper.escapeJson(c.getRarity())).append("\",\n");
            sb.append("        \"price\": ").append(c.getPrice()).append(",\n");
            sb.append("        \"oracleText\": \"").append(JsonHelper.escapeJson(c.getOracleText())).append("\"");

            if (c instanceof CreatureCard) {
                CreatureCard cc = (CreatureCard) c;
                sb.append(",\n        \"power\": \"").append(JsonHelper.escapeJson(cc.getPower())).append("\"");
                sb.append(",\n        \"toughness\": \"").append(JsonHelper.escapeJson(cc.getToughness())).append("\"");
                sb.append(",\n        \"creatureTypes\": \"").append(JsonHelper.escapeJson(cc.getCreatureTypes())).append("\"");
            } else if (c instanceof LandCard) {
                LandCard lc = (LandCard) c;
                sb.append(",\n        \"producedColors\": ").append(serializeStringList(lc.getProducedColors()));
            } else if (c instanceof OtherCard) {
                OtherCard oc = (OtherCard) c;
                sb.append(",\n        \"typeLine\": \"").append(JsonHelper.escapeJson(oc.getTypeLine())).append("\"");
            }

            sb.append("\n      }\n");
            sb.append("    }");
            if (i < entries.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("  ]\n}\n");
        return sb.toString();
    }

    private String serializeStringList(List<String> list) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            sb.append("\"").append(JsonHelper.escapeJson(list.get(i))).append("\"");
            if (i < list.size() - 1) {
                sb.append(", ");
            }
        }
        sb.append("]");
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private Card deserializeCard(Map<String, Object> map) {
        String cardClass = (String) map.getOrDefault("cardClass", "OtherCard");
        String id = (String) map.getOrDefault("id", "");
        String name = (String) map.getOrDefault("name", "Unknown");
        String setName = (String) map.getOrDefault("setName", "Unknown Set");
        String manaCost = (String) map.getOrDefault("manaCost", "");
        int cmc = ((Number) map.getOrDefault("convertedManaCost", 0)).intValue();
        List<String> colors = toStringList(map.get("colors"));
        String rarity = (String) map.getOrDefault("rarity", "common");
        double price = ((Number) map.getOrDefault("price", 0.0)).doubleValue();
        String oracleText = (String) map.getOrDefault("oracleText", "");

        switch (cardClass) {
            case "CreatureCard":
                return new CreatureCard(id, name, setName, manaCost, cmc, colors, rarity, price, oracleText,
                        (String) map.getOrDefault("power", "?"),
                        (String) map.getOrDefault("toughness", "?"),
                        (String) map.getOrDefault("creatureTypes", ""));
            case "LandCard":
                return new LandCard(id, name, setName, manaCost, cmc, colors, rarity, price, oracleText,
                        toStringList(map.get("producedColors")));
            case "InstantCard":
                return new InstantCard(id, name, setName, manaCost, cmc, colors, rarity, price, oracleText);
            case "SorceryCard":
                return new SorceryCard(id, name, setName, manaCost, cmc, colors, rarity, price, oracleText);
            default:
                return new OtherCard(id, name, setName, manaCost, cmc, colors, rarity, price, oracleText,
                        (String) map.getOrDefault("typeLine", "Other"));
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> toStringList(Object obj) {
        List<String> list = new ArrayList<>();
        if (obj instanceof List) {
            for (Object item : (List<Object>) obj) {
                if (item != null) {
                    list.add(item.toString());
                }
            }
        }
        return list;
    }
}
