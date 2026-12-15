# GE Uncut

**Find profitable OSRS flips in seconds, price them on the offer screen, and track your profit automatically. Right inside RuneLite.**

Free. Backed by the full [geuncut.app](https://geuncut.app) toolkit.

**Install:** in RuneLite, open the Plugin Hub and search **GE Uncut**, or see [GE Uncut on the Plugin Hub](https://runelite.net/plugin-hub/show/ge-uncut).

![The GE Uncut panel in RuneLite: the flip finder](docs/screenshots/panel-finder.png)

The panel is four tabs, in this order: **My Flips** (it opens first), **Finder**, **Movers** and **History**, all at RuneLite's native look. The picture above is the Finder.

|  |  |  |
|:--:|:--:|:--:|
| ![My Flips tab: what you made today and all time, and what each GE slot is doing](docs/screenshots/panel-flips.png) | ![Movers tab: what is rising, falling and trading more than usual](docs/screenshots/panel-movers.png) | ![History tab: your finished trades, with Not a flip, Track as a flip and Restore](docs/screenshots/panel-history.png) |
| **My Flips:** what you made today and all time, and one card per GE slot with the real price per item and what you have made so far | **Movers:** what is rising, falling and trading more than usual, with price and volume | **History:** your finished trades, with "Not a flip", "Track as a flip" and "Restore" |

**Finder** keeps only flip suggestions. Every setting (scan, risk, capital, profit and margin bars, items, GE price tips, offer adjustment) lives in one folded Settings row that names your scan and capital; tap it to open them. Items already in your GE slots are left out of the list, so nothing shows in both tabs.

---

The full toolkit (flip finder, movers, high alch, item sets, market news, item pages and the Weekly Rundown) lives at [geuncut.app](https://geuncut.app). The plugin brings the essentials in-client.

## Prices where you set the offer

Open a buy or sell offer and the plugin brings the live market to the offer screen. A one-tap option drops the current price into the box, with quick step-up and step-down amounts around it, so you can take a faster fill or hold out for a wider margin without doing the math. A small on-screen panel shows the item's live buy and sell price and how recently each side last traded, so you always price against the real market. It works for any item, with or without an account.

![Live prices on the GE offer screen](docs/screenshots/offer-helper.png)

## Automatic profit tracking

Link your account and the plugin reports your own GE offer fills, so every flip tracks itself in "My Flips" on geuncut.app. No spreadsheets, no manual entry. My Flips also mirrors your live GE slots (working offers) with the game's own offer timers and the coins each offer has spent so far. Sales to the Grand Exchange tax item sink, which never show up as an offer in the slot, are tracked too.

![My Flips in the panel: a sell offer with the real price per item and what it has made so far](docs/screenshots/my-flips.png)

## Linking (optional)

Fully usable without an account. Linking adds members-item flips and cross-device profit tracking. Click **Link account**, enter the short code shown at `geuncut.app/link`, and you are connected. The plugin never sees your RuneScape or geuncut.app password. **Unlink** revokes the token on the server and clears it from the client, so an unlinked device stops resolving immediately.

## Privacy

**Nothing is sent to any server until you link an account.** Unlinked, the plugin only fetches the public flip list (the same anonymous scan the website serves) and keeps track of your working offers locally.

Once linked, the plugin talks to `geuncut.app` only, over HTTPS, using your personal token. It sends your non-reversible OSRS account hash (used to attribute your offers, not your username), your own GE offer states as the game reports them, and a snapshot of your current GE slots. No credentials are ever transmitted. Your own data only ever goes to `https://geuncut.app/api/plugin/`: `flips`, `movers`, `positions`, `offer-states`, `offers`, and `link`. Live prices and charts come from `https://geuncut.app/api/market/`, which only needs the item.

## Building

Supports RuneLite 1.13 and later, including Grand Exchange prices and coins spent above 2,147,483,647.

Standard RuneLite external plugin. `./gradlew build` compiles and tests; `./gradlew run` launches a developer-mode client with the plugin loaded.

## License

BSD 2-Clause. See [LICENSE](LICENSE).