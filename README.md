[English](README.md) | [日本語](README.ja.md)

# AuctionMod (Forge 1.20.1)

A flea market and auction system for Minecraft, with a yen-based virtual currency. Trade with other players and with NPC villagers, even in single player.

> This is the **Forge 1.20.1** branch (`forge-1.20.1`). For NeoForge 26.1.2, see the [`main`](https://github.com/stangler/auction-mod-minecraft-win/tree/main) branch.

> **Note:** All in-game text (menus and messages) is currently **Japanese only**.

## Features

- **Flea market**: list the stack in your main hand at a fixed price, buy from others, filter by category, and cancel your own listings.
- **Auction**: list one item for 3 minutes, 30 minutes or 1 hour (up to 3 active listings per player). Bids are announced in chat, and bid history appears when you hover over a listing.
- **NPC traders**: villagers and other NPCs list items, buy from the flea market and bid in auctions.
- **Currency**: every player receives ¥10,000 on first login.
- **Fee**: 5% (at least ¥1) is taken from the seller only when an item sells.
- **Offline delivery**: items won, or returned unsold, while you are offline arrive at your next login.

## Requirements

- Minecraft Java Edition 1.20.1
- Forge 47.4.0 or later
- Java 17

For multiplayer, install the mod on both the server and every client.

## Installation

1. Install Forge for Minecraft 1.20.1.
2. Put `auctionmod-forge-1.20.1-1.0.0.jar` into your `mods` folder.
3. Start Minecraft with the Forge profile.

## Commands

| Command | Description |
|---|---|
| `/market open` | Open the flea market |
| `/market balance` | Show your balance |
| `/auction open` | Open the auction |
| `/market give <amount>` | Add money to yourself (operators / cheats only) |

## How auctions work

- The first bid must be at least the starting price; each later bid must be higher than the current one.
- A listing with no bids can be cancelled. Once someone has bid, it cannot.
- Unsold items are returned to the seller.

**Known limitation:** bidding does not reserve money. A player who spends it before the auction ends can still receive the item.

## Saved data

Market data is stored in the world folder: `data/auctionmod_data.dat` and `data/auctionmod_auctions.dat`.

## Building from source

Requires Java 17.

```powershell
.\gradlew.bat build
```

The JAR is written to `build/libs/`. On Linux / macOS, use `./gradlew build`.

## License

[MIT License](LICENSE)
