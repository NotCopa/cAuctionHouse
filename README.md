![neon-pixel-cauctionhouse-banner.png](https://user73262.na.imgto.link/public/20261212/fa9a812e6e367ed1e36e03c1-neon-pixel-cauctionhouse-banner.png)

# cAuctionHouse

**A complete, fast and polished auction house for Minecraft servers.**

Browse listings, trade safely, manage offers and explore Minecraft sprites — all through intuitive menus.

![Version](https://img.shields.io/badge/Version-v1.0.2-00CFFF?style=for-the-badge) ![Paper support](https://img.shields.io/badge/Paper-1.21.8%20--%2026.3-00CFFF?style=for-the-badge) ![Java](https://img.shields.io/badge/Java-25-00CFFF?style=for-the-badge) ![Vault](https://img.shields.io/badge/Vault-Required-33D69F?style=for-the-badge) ![PlaceholderAPI](https://img.shields.io/badge/PlaceholderAPI-Supported-A78BFA?style=for-the-badge)

[Features](#features) · [Showcase](#showcase) · [Installation](#installation) · [Commands](#commands) · [Sprites](#sprites) · [PlaceholderAPI](#placeholderapi)

---

## Overview

**cAuctionHouse** is a menu-based auction house plugin that lets players list items, browse the market, search for what they need, make price offers and manage their own listings.

It is designed for **Paper and compatible server forks such as Leaf**, with support for Minecraft versions **1.21.8 through 26.3**.

## Features

| Feature | Description |
| --- | --- |
| **Auction menus** | Browse, search, sort and filter active listings through easy-to-use menus. |
| **Player listings** | Use `/ah view <player>` to view the items listed by a specific player. |
| **Price offers** | Players can offer a price; the seller can accept or deny it. The default minimum offer is 30% of the listing price. |
| **Personal inventory** | Manage your active listings and claim returned items. |
| **Minecraft sprites** | Automatically resolve item and block sprites using the correct atlas for the running Minecraft version. |
| **Sprite browser** | Browse Minecraft sprites in-game with `/ahadmin sprites`. |
| **Base64 sprite menu** | Manage and preview saved Base64 head textures with `/cah base64 menu`. |
| **Container previews** | Display the contents of shulker boxes and bundles. |
| **PlaceholderAPI** | Read PlaceholderAPI placeholders in messages, menus and dialogs, and use cAuctionHouse placeholders anywhere. |
| **Custom messages** | Send messages through chat, action bar or title, or disable an individual message. |
| **Economy and taxes** | Vault economy integration, configurable tax and listing prices. |
| **Listing limits** | Set listing limits globally or through permission nodes. |
| **Expiry and notices** | Configure listing expiration and join notifications. |
| **Flexible dates** | Use Jalali or Gregorian date display. |
| **Convenient pricing** | Supports price suffixes such as `k`, `m` and `b`, plus search dialogs. |
| **Performance** | Uses cached text, titles, statistics and item encoding, with asynchronous data saving. |

## Showcase

### Auction menu

![cAuctionHouse main auction menu](docs/menu-main.png)

*Main auction menu — browse listings and use the navigation controls.*

### Listing information

| Player listing | Item listing |
| --- | --- |
| ![Player listing information](docs/tooltip-player.png) | ![Grass Block listing information](docs/grass-block-tooltip.png) |

*Preview images are illustrative. Item icons and player heads are rendered by Minecraft in-game.*

## Compatibility and Requirements

| Requirement | Supported version / status |
| --- | --- |
| **Minecraft** | 1.21.8 – 26.3 |
| **Server software** | Paper or a compatible fork such as Leaf |
| **Java** | Java 25 |
| **Vault** | Required |
| **Economy provider** | Required, through Vault |
| **PlaceholderAPI** | Optional |
| **Minecraft sprite features** | Minecraft 1.21.9 or newer |

> **Note:** Sprite atlases changed in newer Minecraft versions. cAuctionHouse selects the appropriate item or block atlas for the server version.

## Installation

1. Download `cAuctionHouse-1.0.2.jar`.
2. Install **Vault** and an economy plugin that hooks into Vault.
3. Put the cAuctionHouse JAR in your server's `plugins/` directory.
4. Start or restart the server.
5. Edit the generated configuration files to match your server.
6. Apply configuration changes with `/ahadmin reload`.

### Updating from v1.0.0

On the first start after updating, the old `menus.yml`, `messages.yml` and `dialogs.yml` files containing the previous sprite tags are moved to:

```text
plugins/cAuctionHouse/backup-config-v1/
```

Fresh default versions of those files are then generated. Main settings from `config.yml` — including tax, limits, prices, dates and blacklist settings — are carried over. **`data.yml` is not modified.**

## Commands

### Player commands

| Command | Description | Permission |
| --- | --- | --- |
| `/ah` | Open the auction house. | `cauctionhouse.use` |
| `/ah sell <price> [amount]` | List the item in your hand for sale. | `cauctionhouse.sell` |
| `/ah search [text]` | Search auction listings. | `cauctionhouse.use` |
| `/ah view <player>` | View a player's active listings. | `cauctionhouse.view` |
| `/ah myitems` | Open your listings and claimable items. | `cauctionhouse.use` |
| `/ah help` | Open the in-game guide. | `cauctionhouse.use` |

### Admin commands

| Command | Description | Permission |
| --- | --- | --- |
| `/ahadmin manage` | Open the listing management menu. | `cauctionhouse.admin` |
| `/ahadmin sprites` | Browse Minecraft item, block and material sprites. | `cauctionhouse.admin` |
| `/ahadmin list [player]` | List auction entries, optionally for a player. | `cauctionhouse.admin` |
| `/ahadmin info <id>` | View information about a listing. | `cauctionhouse.admin` |
| `/ahadmin remove <id>` | Remove a listing. | `cauctionhouse.admin` |
| `/ahadmin setprice <id> <price>` | Change a listing's price. | `cauctionhouse.admin` |
| `/ahadmin clear <player>` | Clear a player's auction listings. | `cauctionhouse.admin` |
| `/ahadmin reload` | Reload the plugin configuration. | `cauctionhouse.admin` |

### Base64 sprite commands

| Command | Description | Permission |
| --- | --- | --- |
| `/cah base64 menu` | Open the Base64 sprite menu. | `cauctionhouse.admin` |
| `/cah base64 add <base64>` | Save a head texture Base64 value. | `cauctionhouse.admin` |
| `/cah base64 remove <base64 or list number>` | Remove a saved Base64 entry. | `cauctionhouse.admin` |
| `/cah base64 list` | Preview saved sprites in chat. | `cauctionhouse.admin` |

**Additional permissions**

- `cauctionhouse.offer` — allows players to submit price offers.
- `cauctionhouse.limit.<number>` — sets a player's listing limit.
- `cauctionhouse.limit.unlimited` — grants an unlimited listing limit.

## Sprites

cAuctionHouse supports Minecraft item and block sprites and chooses the appropriate atlas for the running version.

- On Minecraft **1.21.11 and newer**, item sprites use the `items` atlas and block sprites use the `blocks` atlas.
- Use `/ahadmin sprites` to browse **Items**, **Blocks** and **Materials**.
- Select an entry to copy its sprite tag.
- Older sprite tags, such as `<sprite:item/paper>`, are automatically repaired.
- Sprite mappings can be overridden per material.

### Sprite examples

```text
<sprite:items:item/gold_ingot>
<sprite:blocks:block/stone>
```

### Sprite configuration

```yaml
sprite:
  item-atlas: auto
  overrides:
    barrier: "items:item/barrier"
```

The `item-atlas` setting accepts `auto`, `items` or `blocks`. In normal use, `auto` is recommended.

Player heads can also be used in menu text:

```text
<head:PlayerName>
```

### Base64 head textures

Administrators can use the Base64 commands to save, browse and remove head texture values. Open `/cah base64 menu` for the interactive menu.

Use **Copy sprite** to copy the text component for use in `/tellraw`, or **Copy Base64** to copy the raw texture value. The in-game chat input is limited to 256 characters; longer Base64 values can be added from the server console.

## Messages and Formatting

Messages can be configured in `messages.yml`. Each message can specify where it should be sent:

```yaml
listed: "<prefix><#3ddc97>Listed <item> for <price>"
purchased: "[actionbar] <#3ddc97>You bought <item>"
offer-sent: "[title] <#3ddc97>Offer sent || <#8aa0ad>to <seller>"
inventory-full: "[none]"
```

Supported message types:

| Prefix | Behaviour |
| --- | --- |
| No prefix | Sends the message in chat. |
| `[actionbar]` | Sends the message in the action bar. |
| `[title]` | Sends a title and optional subtitle. Use `||` to separate them. |
| `[none]` | Disables that message. |

Message text supports MiniMessage formatting, including color tags and hex colors. You can customize the formatting in the configuration files.

## PlaceholderAPI

PlaceholderAPI is optional. When installed, cAuctionHouse can parse external `%placeholder%` values in messages, menus and dialogs. cAuctionHouse also registers the following placeholders:

| Placeholder | Description |
| --- | --- |
| `%cauctionhouse_selling%` | Your active listings. |
| `%cauctionhouse_limit%` | Your listing limit. |
| `%cauctionhouse_remaining%` | Number of listings you can still add. |
| `%cauctionhouse_returned%` | Items waiting to be claimed. |
| `%cauctionhouse_pending_offers%` | Offers waiting on your listings. |
| `%cauctionhouse_value%` | Total price of your active listings. |
| `%cauctionhouse_next_expiry%` | Time until your next listing expires. |
| `%cauctionhouse_listings_of_<player>%` | Number of active listings owned by a player. |
| `%cauctionhouse_value_of_<player>%` | Total value of a player's active listings. |
| `%cauctionhouse_total_active%` | Total active listings on the server. |
| `%cauctionhouse_total_value%` | Total value of all active listings. |
| `%cauctionhouse_tax%` | Current tax setting. |
| `%cauctionhouse_duration%` | Listing duration setting. |
| `%cauctionhouse_offer_min%` | Minimum offer setting. |
| `%cauctionhouse_min_price%` | Minimum listing price. |
| `%cauctionhouse_max_price%` | Maximum listing price. |

Placeholder values are cached and refreshed when listings change, helping reduce repeated work when used on scoreboards or other frequently updated displays.

## Configuration Files

The plugin generates and uses these main configuration files:

| File | Purpose |
| --- | --- |
| `config.yml` | Main settings such as tax, limits, prices, dates and blacklist options. |
| `messages.yml` | Player-facing messages and message delivery types. |
| `menus.yml` | Menu layouts and displayed text. |
| `dialogs.yml` | Search and other dialog settings. |
| `data.yml` | Stored auction data. |

After editing configuration files, run `/ahadmin reload` to apply the changes.

## Credits

**Made with care for the Minecraft community.**

Created by **NoCoPa**.

*cAuctionHouse v1.0.2 · Paper 1.21.8 – 26.3*
