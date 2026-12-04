# MTG Card Collection Manager (ITCS 3112 Final Project)

A console-based Java application that queries the live [Scryfall API](https://scryfall.com/docs/api) for Magic: The Gathering card data and allows users to build, inspect, analyze, and locally save a personal card collection.

## How to Compile and Run

> **Important:** Because the classes belong to the `mtgmanager` package, always compile and run from the root `MTGCardCollectionManager` folder (not inside `src/mtgmanager/`).

### Option 1: Helper Scripts
- **macOS / Linux:**
  ```bash
  chmod +x run.sh && ./run.sh
  ```
- **Windows:**
  ```cmd
  run.bat
  ```

### Option 2: Manual Command Line (`javac` & `java`)
Open a terminal inside the `MTGCardCollectionManager` folder and run:
- **macOS / Linux:**
  ```bash
  mkdir -p bin && javac -d bin $(find src -name "*.java") && java -cp bin mtgmanager.Main
  ```
- **Windows (Command Prompt):**
  ```cmd
  if not exist bin mkdir bin
  javac -d bin src\mtgmanager\*.java src\mtgmanager\model\*.java src\mtgmanager\service\*.java src\mtgmanager\storage\*.java
  java -cp bin mtgmanager.Main
  ```

## Operating Instructions & Commands

| Command | Description | Example |
| :--- | :--- | :--- |
| `search <name>` | Queries the Scryfall API for cards matching `<name>` and displays a numbered list. | `search Lightning Bolt` |
| `details <num>` | Displays full details (oracle text, mana cost, rarity, price, type-specific stats) for search result `#<num>`. | `details 1` |
| `add <num> [qty]` | Adds `<qty>` copies (default `1`) of search result `#<num>` to your collection. | `add 1 4` |
| `view` | Displays all cards currently in your collection along with owned quantities and prices. | `view` |
| `remove <name> [qty]` | Removes `<qty>` copies (default `1`) of `<name>` from your collection. | `remove Lightning Bolt 2` |
| `stats` | Displays total card count, total estimated USD value, non-land mana curve, and color distribution. | `stats` |
| `save` | Manually saves your current collection to `data/collection.json`. | `save` |
| `help` | Lists all available commands and syntax. | `help` |
| `exit` | Saves your collection to `data/collection.json` and exits the application. | `exit` |
