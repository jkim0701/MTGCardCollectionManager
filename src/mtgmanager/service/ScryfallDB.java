package mtgmanager.service;

import mtgmanager.model.Card;
import mtgmanager.model.CreatureCard;
import mtgmanager.model.InstantCard;
import mtgmanager.model.LandCard;
import mtgmanager.model.OtherCard;
import mtgmanager.model.SorceryCard;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ScryfallDB {
    private static final String DEFAULT_BASE_URL = "https://api.scryfall.com";
    private static final long MIN_REQUEST_INTERVAL_MS = 100L;

    private final String baseUrl;
    private final HttpClient httpClient;
    private long lastRequestTimeMs;

    public ScryfallDB() {
        this(DEFAULT_BASE_URL);
    }

    public ScryfallDB(String baseUrl) {
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.lastRequestTimeMs = 0L;
    }

    // ensures that the Scryfall API is not queried more than once every 100 milliseconds, as per their rate limit guidelines.
    @SuppressWarnings("unchecked")
    public List<Card> searchByName(String query) throws IOException, InterruptedException {
        if (query == null || query.trim().isEmpty()) {
            return new ArrayList<>();
        }
        respectRateLimit();
        String encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8);
        URI uri = URI.create(baseUrl + "/cards/search?q=" + encoded);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent", "MTGCardCollectionManager/1.0 (StudentProject)")
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        lastRequestTimeMs = System.currentTimeMillis();

        if (response.statusCode() == 404) {
            return new ArrayList<>();
        }
        if (response.statusCode() != 200) {
            throw new IOException("Scryfall API returned HTTP status " + response.statusCode());
        }

        Object parsed = JsonHelper.parse(response.body());
        if (!(parsed instanceof Map)) {
            throw new IOException("Unexpected response format from Scryfall API.");
        }

        Map<String, Object> root = (Map<String, Object>) parsed;
        Object dataObj = root.get("data");
        if (!(dataObj instanceof List)) {
            return new ArrayList<>();
        }

        List<Object> dataList = (List<Object>) dataObj;
        List<Card> results = new ArrayList<>();
        int limit = Math.min(dataList.size(), 15);
        for (int i = 0; i < limit; i++) {
            if (dataList.get(i) instanceof Map) {
                results.add(parseCardFromMap((Map<String, Object>) dataList.get(i)));
            }
        }
        return results;
    }

    @SuppressWarnings("unchecked")
    public Card getCardDetails(String id) throws IOException, InterruptedException {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Card ID cannot be empty.");
        }
        respectRateLimit();
        String encodedId = URLEncoder.encode(id.trim(), StandardCharsets.UTF_8);
        URI uri = URI.create(baseUrl + "/cards/" + encodedId);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent", "MTGCardCollectionManager/1.0 (StudentProject)")
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        lastRequestTimeMs = System.currentTimeMillis();

        if (response.statusCode() != 200) {
            throw new IOException("Unable to fetch card details (HTTP " + response.statusCode() + ")");
        }

        Object parsed = JsonHelper.parse(response.body());
        if (!(parsed instanceof Map)) {
            throw new IOException("Invalid card JSON from Scryfall.");
        }
        return parseCardFromMap((Map<String, Object>) parsed);
    }

    private void respectRateLimit() throws InterruptedException {
        long now = System.currentTimeMillis();
        long elapsed = now - lastRequestTimeMs;
        if (lastRequestTimeMs > 0 && elapsed < MIN_REQUEST_INTERVAL_MS) {
            Thread.sleep(MIN_REQUEST_INTERVAL_MS - elapsed);
        }
    }

    @SuppressWarnings("unchecked")
    public static Card parseCardFromMap(Map<String, Object> map) {
        String id = getString(map, "id", "");
        String name = getString(map, "name", "Unknown");
        String setName = getString(map, "set_name", "Unknown Set");
        String typeLine = getString(map, "type_line", "");
        String rarity = getString(map, "rarity", "common");

        String manaCost = getString(map, "mana_cost", "");
        String oracleText = getString(map, "oracle_text", "");
        List<String> colors = getStringList(map, "colors");

        if ((manaCost.isEmpty() || oracleText.isEmpty()) && map.get("card_faces") instanceof List) {
            List<Object> faces = (List<Object>) map.get("card_faces");
            if (!faces.isEmpty() && faces.get(0) instanceof Map) {
                Map<String, Object> frontFace = (Map<String, Object>) faces.get(0);
                if (manaCost.isEmpty()) {
                    manaCost = getString(frontFace, "mana_cost", "");
                }
                if (oracleText.isEmpty()) {
                    oracleText = getString(frontFace, "oracle_text", "");
                }
                if (colors.isEmpty()) {
                    colors = getStringList(frontFace, "colors");
                }
            }
        }

        int cmc = 0;
        Object cmcObj = map.get("cmc");
        if (cmcObj instanceof Number) {
            cmc = (int) Math.round(((Number) cmcObj).doubleValue());
        }

        double price = 0.0;
        if (map.get("prices") instanceof Map) {
            Map<String, Object> prices = (Map<String, Object>) map.get("prices");
            String usd = getString(prices, "usd", "");
            if (usd.isEmpty()) {
                usd = getString(prices, "usd_foil", "");
            }
            if (!usd.isEmpty()) {
                try {
                    price = Double.parseDouble(usd);
                } catch (NumberFormatException ignored) {
                    price = 0.0;
                }
            }
        }

        String lowerType = typeLine.toLowerCase();
        if (lowerType.contains("creature")) {
            String power = getString(map, "power", "?");
            String toughness = getString(map, "toughness", "?");
            String subtypes = "";
            int dashIdx = typeLine.indexOf('—');
            if (dashIdx < 0) {
                dashIdx = typeLine.indexOf('-');
            }
            if (dashIdx >= 0 && dashIdx + 1 < typeLine.length()) {
                subtypes = typeLine.substring(dashIdx + 1).trim();
            }
            return new CreatureCard(id, name, setName, manaCost, cmc, colors, rarity, price, oracleText,
                    power, toughness, subtypes);
        } else if (lowerType.contains("land")) {
            List<String> produced = getStringList(map, "produced_mana");
            return new LandCard(id, name, setName, manaCost, cmc, colors, rarity, price, oracleText, produced);
        } else if (lowerType.contains("instant")) {
            return new InstantCard(id, name, setName, manaCost, cmc, colors, rarity, price, oracleText);
        } else if (lowerType.contains("sorcery")) {
            return new SorceryCard(id, name, setName, manaCost, cmc, colors, rarity, price, oracleText);
        } else {
            return new OtherCard(id, name, setName, manaCost, cmc, colors, rarity, price, oracleText, typeLine);
        }
    }

    private static String getString(Map<String, Object> map, String key, String defaultVal) {
        Object val = map.get(key);
        return val instanceof String ? (String) val : defaultVal;
    }

    @SuppressWarnings("unchecked")
    private static List<String> getStringList(Map<String, Object> map, String key) {
        List<String> result = new ArrayList<>();
        Object val = map.get(key);
        if (val instanceof List) {
            for (Object item : (List<Object>) val) {
                if (item != null) {
                    result.add(item.toString());
                }
            }
        }
        return result;
    }
}
