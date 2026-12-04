package mtgmanager;

import mtgmanager.model.Card;
import mtgmanager.model.Collection;
import mtgmanager.model.CollectionEntry;
import mtgmanager.service.ScryfallDB;
import mtgmanager.storage.CollectionStorage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class Main {
    private static final String DEFAULT_SAVE_PATH = "data/collection.json";

    private final ScryfallDB scryfallDB;
    private final CollectionStorage storage;
    private Collection collection;
    private List<Card> searchResults;
    private boolean running;
    private boolean safeToOverwrite;

    public Main() {
        this.scryfallDB = new ScryfallDB();
        this.storage = new CollectionStorage(DEFAULT_SAVE_PATH);
        this.collection = new Collection();
        this.searchResults = new ArrayList<>();
        this.running = true;
        this.safeToOverwrite = true;
    }

// loads saved data. safeToOverwrite = false if the saved data is malformed and cannot be loaded, to prevent overwriting it.
    public static void main(String[] args) {
        Main app = new Main();
        app.run();
    }

    public void run() {
        System.out.println("====================================================");
        System.out.println("         MTG Card Collection Manager (v1.0)         ");
        System.out.println("====================================================");

        try {
            boolean existed = Files.exists(Paths.get(storage.getFilePath()));
            this.collection = storage.load();
            if (existed) {
                System.out.println("Loaded saved collection (" + collection.getTotalCardCount() + " cards) from " + storage.getFilePath());
            } else {
                System.out.println("No saved collection found. Starting with an empty collection.");
            }
        } catch (IOException e) {
            System.out.println("WARNING: " + e.getMessage());
            System.out.println("Starting with a temporary empty collection. Your existing save file will NOT be overwritten.");
            this.collection = new Collection();
            this.safeToOverwrite = false;
        }

        System.out.println("Type 'help' to see available commands.\n");

        try (Scanner scanner = new Scanner(System.in)) {
            while (running) {
                System.out.print("mtg> ");
                if (!scanner.hasNextLine()) {
                    break;
                }
                String input = scanner.nextLine().trim();
                if (input.isEmpty()) {
                    continue;
                }
                handleCommand(input);
            }
        }

        saveAndExit();
    }

// User input is split into command and argument. Commands are case-insensitive. Arguments are trimmed of whitespace.
    public void handleCommand(String input) {
        String[] parts = input.split("\\s+", 2);
        String command = parts[0].toLowerCase();
        String argument = parts.length > 1 ? parts[1].trim() : "";

        switch (command) {
            case "search":
                handleSearch(argument);
                break;
            case "details":
            case "inspect":
                handleDetails(argument);
                break;
            case "add":
                handleAdd(argument);
                break;
            case "remove":
                handleRemove(argument);
                break;
            case "view":
            case "collection":
            case "list":
                handleViewCollection();
                break;
            case "stats":
                handleStats();
                break;
            case "save":
                handleManualSave();
                break;
            case "help":
                showHelp();
                break;
            case "exit":
            case "quit":
                running = false;
                break;
            default:
                System.out.println("Unknown command: '" + command + "'. Type 'help' to list valid commands.");
        }
    }

    private void handleSearch(String query) {
        if (query.isEmpty()) {
            System.out.println("Usage: search <card name>   (Example: search Lightning Bolt)");
            return;
        }
        System.out.println("Searching Scryfall for \"" + query + "\"...");
        try {
            List<Card> results = scryfallDB.searchByName(query);
            this.searchResults = results;
            if (results.isEmpty()) {
                System.out.println("No cards found matching \"" + query + "\".");
                return;
            }
            System.out.println("Search Results (" + results.size() + "):");
            for (int i = 0; i < results.size(); i++) {
                System.out.printf("  [%d] %s%n", i + 1, results.get(i).toSummaryString());
            }
            System.out.println("Use 'details <number>' to inspect a card or 'add <number> [qty]' to add it.");
        } catch (IOException e) {
            System.out.println("Network/API error while contacting Scryfall: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Search interrupted.");
        }
    }

    private void handleDetails(String arg) {
        if (searchResults.isEmpty()) {
            System.out.println("No active search results. Run 'search <card name>' first.");
            return;
        }
        int index = parseResultIndex(arg);
        if (index < 0) {
            System.out.println("Usage: details <result number>   (1 to " + searchResults.size() + ")");
            return;
        }
        System.out.println(searchResults.get(index).toDetailedString());
    }

    private void handleAdd(String arg) {
        if (searchResults.isEmpty()) {
            System.out.println("No active search results. Run 'search <card name>' first.");
            return;
        }
        if (arg.isEmpty()) {
            System.out.println("Usage: add <result number> [quantity]   (Example: add 1 4)");
            return;
        }
        String[] tokens = arg.split("\\s+");
        int index = parseResultIndex(tokens[0]);
        if (index < 0) {
            System.out.println("Invalid result number. Choose a number between 1 and " + searchResults.size() + ".");
            return;
        }

        int qty = 1;
        if (tokens.length > 1) {
            try {
                qty = Integer.parseInt(tokens[1]);
                if (qty <= 0) {
                    System.out.println("Quantity must be a positive integer.");
                    return;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid quantity '" + tokens[1] + "'. Please enter a whole number.");
                return;
            }
        }

        Card selected = searchResults.get(index);
        collection.addCard(selected, qty);
        System.out.println("Added " + qty + "x " + selected.getName() + " (" + selected.getSetName() + ") to your collection.");
    }
// trailing whitespace is trimmed from the card name, and the last token is checked for a quantity. If it's a valid positive integer, it's used as the quantity; otherwise, the default of 1 is used.
    private void handleRemove(String arg) {
        if (collection.isEmpty()) {
            System.out.println("Your collection is currently empty.");
            return;
        }
        if (arg.isEmpty()) {
            System.out.println("Usage: remove <card name> [quantity]   (Example: remove Lightning Bolt 2)");
            return;
        }

        String cardName = arg;
        int qty = 1;
        int lastSpace = arg.lastIndexOf(' ');
        if (lastSpace > 0) {
            String possibleQty = arg.substring(lastSpace + 1).trim();
            try {
                int parsedQty = Integer.parseInt(possibleQty);
                if (parsedQty > 0) {
                    qty = parsedQty;
                    cardName = arg.substring(0, lastSpace).trim();
                }
            } catch (NumberFormatException ignored) {
            }
        }

        boolean removed = collection.removeCard(cardName, qty);
        if (removed) {
            System.out.println("Removed up to " + qty + "x \"" + cardName + "\" from your collection.");
        } else {
            System.out.println("Card \"" + cardName + "\" was not found in your collection.");
        }
    }

    private void handleViewCollection() {
        if (collection.isEmpty()) {
            System.out.println("Your collection is empty. Use 'search <name>' and 'add <number>' to add cards.");
            return;
        }
        System.out.println("Your Collection (" + collection.getTotalCardCount() + " total cards, "
                + collection.getEntries().size() + " unique):");
        int idx = 1;
        for (CollectionEntry entry : collection.getEntries()) {
            System.out.printf("  %d. [%dx] %s%n", idx++, entry.getQuantity(), entry.getCard().toSummaryString());
        }
    }

    private void handleStats() {
        if (collection.isEmpty()) {
            System.out.println("Your collection is empty—add cards first to view statistics.");
            return;
        }
        System.out.println("========================================");
        System.out.println("         Collection Statistics          ");
        System.out.println("========================================");
        System.out.println("Total Cards:           " + collection.getTotalCardCount());
        System.out.println("Unique Entries:        " + collection.getEntries().size());
        System.out.printf("Total Estimated Value: $%.2f%n", collection.getTotalValue());

        System.out.println("\nMana Curve (Non-Land Spells by CMC):");
        Map<Integer, Integer> curve = collection.getManaCurve();
        if (curve.isEmpty()) {
            System.out.println("  (No non-land cards in collection)");
        } else {
            for (Map.Entry<Integer, Integer> e : curve.entrySet()) {
                String bar = "*".repeat(Math.min(e.getValue(), 30));
                System.out.printf("  CMC %2d: %-3d %s%n", e.getKey(), e.getValue(), bar);
            }
        }

        System.out.println("\nColor Distribution:");
        Map<String, Integer> colors = collection.getColorDistribution();
        for (Map.Entry<String, Integer> e : colors.entrySet()) {
            System.out.printf("  %-11s: %d%n", e.getKey(), e.getValue());
        }
        System.out.println("========================================");
    }

    private void handleManualSave() {
        if (!safeToOverwrite) {
            System.out.println("Save blocked to protect existing malformed file at " + storage.getFilePath());
            return;
        }
        try {
            storage.save(collection);
            System.out.println("Collection saved to " + storage.getFilePath());
        } catch (IOException e) {
            System.out.println("Error saving collection: " + e.getMessage());
        }
    }

    public void showHelp() {
        System.out.println("Available Commands:");
        System.out.println("  search <name>          Search Scryfall for MTG cards by name");
        System.out.println("  details <num>          View full details of a search result");
        System.out.println("  add <num> [qty]        Add search result #<num> to collection (default qty: 1)");
        System.out.println("  view                   Display all cards currently in your collection");
        System.out.println("  remove <name> [qty]    Remove copies of a card from your collection (default qty: 1)");
        System.out.println("  stats                  View total value, mana curve, and color distribution");
        System.out.println("  save                   Manually save your collection to disk");
        System.out.println("  help                   Display this command menu");
        System.out.println("  exit                   Save collection and exit the program");
    }

    private int parseResultIndex(String token) {
        if (token == null || token.isEmpty()) {
            return -1;
        }
        try {
            int num = Integer.parseInt(token);
            if (num >= 1 && num <= searchResults.size()) {
                return num - 1;
            }
        } catch (NumberFormatException ignored) {
        }
        return -1;
    }
// exiting only saves if the collection was loaded successfully; otherwise, it warns the user that the malformed save file will not be overwritten.
    private void saveAndExit() {
        if (safeToOverwrite) {
            try {
                storage.save(collection);
                System.out.println("Collection saved to " + storage.getFilePath() + ". Goodbye!");
            } catch (IOException e) {
                System.out.println("Warning: Could not save collection on exit: " + e.getMessage());
            }
        } else {
            System.out.println("Exited without overwriting malformed save file.");
        }
    }
}
