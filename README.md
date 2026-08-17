# OreForge — Box Tycoon

*"Mine your box. Build your empire."*

A Box + Tycoon hybrid Minecraft plugin built for Minehut (or any Paper/Spigot 1.21.x server).

## What it does

- **Personal mining boxes**: every player gets their own private mining plot (auto-created on first join). Mine ore blocks, they auto-sell into your balance, and the box refills itself over time.
- **Pickaxe upgrades**: spend earnings to raise your sell multiplier, up to a configurable max level.
- **Tycoon generators**: buy passive-income blocks (Iron → Netherite tier) and place them in your box. They generate money every tick, even while you're offline, up to a storage cap you collect by right-clicking.
- **Prestige**: reset your pickaxe level at a level threshold for a permanent, stacking multiplier bonus.
- **GUI menus**: `/box` opens a hub with teleport, pickaxe shop, generator shop, gem shop, prestige, and stats — no chat commands needed for shopping.
- **Self-contained economy**: no Vault/EssentialsX dependency required — works out of the box on a free Minehut plan.

## Monetization systems (P2W)

⚠️ **Know before you launch:** Mojang's Commercial Usage Guidelines technically only permit selling cosmetics/convenience, not direct gameplay advantage. Everything below sells power. Enforcement against small servers is rare, but it's a real (if low) risk, and heavy P2W typically hurts long-term free-player retention. Build it in eyes-open.

- **Two-currency economy**: Coins (earned in-game) + **Gems** (premium, real-money only).
- **8-tier rank ladder**: MINER → PROSPECTOR → VIP → EXCAVATOR → MVP → TYCOON → BARON → LEGEND, each with an escalating sell-multiplier bonus (+15% up to +300%) and generator slot bonus (+2 up to +30). Integrates through **LuckPerms** — OreForge checks permission nodes (`oreforge.rank.miner` through `.legend`), so you grant them to LuckPerms groups:
  ```
  /lp creategroup miner
  /lp group miner permission set oreforge.rank.miner true
  /lp group miner parent set default
  ```
  Repeat for `prospector`, `vip`, `excavator`, `mvp`, `tycoon`, `baron`, `legend`. Assign a player with `/lp user <name> parent set vip`. **List order in `config.yml`'s `ranks:` section matters** — highest rank first, since RankManager takes the first permission match a player has.
- **Generator slot caps**: free players get a base of 4 generator slots (`generator-slots.free-base`), scaling up through all 8 ranks.
- **Gem-only generators (tiers 6-10)**: far more powerful than anything earnable for free, bought only with Gems via the in-game Gem Shop.
- **Crystal Ore**: a premium placeable block, gem-purchased, sells for a large one-time payout ($2,000 by default) when mined. Exploit-proof — only blocks placed from a tagged, purchased item register as sellable at that price, so players can't fake it with a normal Amethyst Block.
- **4 crate types** — Common, Rare, Legendary (all Gem-purchased), and Vote (free, granted for voting). Each has its own weighted, mixed reward table — any combination of Coins/Gems/Crystal Ore per roll — with explicit jackpot entries that trigger a server-wide broadcast.
- **Progression Boosts — the most direct pay-to-win lever in the plugin**: **Level Skip** (instant +5 pickaxe levels) and **XP Surge** (instant +500 Battle Pass XP), both Gem-purchased consumables. This is literally "pay to level up faster," not just a multiplier — watch day-7 retention closely after these ship, and soften the price-to-power ratio (`progression-boosts` in config) if it drops.

### Connecting real money → in-game Gems (Tebex)

Tebex packages execute server commands on purchase. Set each Gem package's delivery command to:
```
oreforge givegems {player} 500
```
(swap `500` for however many Gems that package sells). This is the same command hook a support team would use manually if a payment needs correcting — see the admin command table below.

## New this round: retention & funnel features

- **New-player boost**: +50% sell multiplier for a player's first 2 hours (config: `new-player-boost`), applied automatically, no purchase needed — helps hook new players before they'd otherwise bounce.
- **Sell Boosters**: Gem-purchased consumable, right-click to activate a temporary sell bonus (default +100% for 15 minutes). Stacks with rank bonus and the new-player boost.
- **Login streaks**: consecutive-day login rewards (Coins/Gems), configurable per day in `login-streak.rewards`, resets if a day is missed.
- **`/top prestige|networth|playtime`**: three more leaderboards alongside `/baltop` and `/gemtop`. Net worth = balance + the coin-equivalent value of everything you've placed (Gem-tier generators convert via `gems.coin-value` so both currencies compare fairly).
- **Playtime tracking**: accumulated in the background, flushed to disk every autosave (5 min) and on quit, so a crash never loses more than a few minutes of tracked time.

## New this round: tutorial, events, cosmetics

- **Starter tutorial**: on first join, guides new players through mine → open `/box` → upgrade pickaxe → place a generator, with a small Coins+Gems reward on completion. No configuration needed beyond `tutorial.mine-target` and the reward amounts.
- **Server-wide events**: `/oreforge event start-double-sell [hours]` runs a temporary sell-bonus window server-wide (stacks with rank/booster/new-player bonuses), broadcast to everyone when it starts. `/oreforge event orerain` is a one-shot admin trigger that seeds a few bonus-value ore blocks into every player's box at once — good for a surprise hype moment. **Note:** event state is intentionally in-memory only, not saved to disk — a server restart clears any active event rather than risking one running forever if a restart happens mid-event.
- **Cosmetics**: `/cosmetics` lists particle trails, chat tags, and **box themes**. Each unlocks either by Gem purchase or by rank permission (config: `cosmetics.trails` / `cosmetics.tags` / `cosmetics.themes`), and selecting a not-yet-owned one auto-purchases it if you have enough Gems. Box themes place a colored border around your box's perimeter (Amethyst, Blackstone, Packed Ice, etc.) — purely cosmetic, no gameplay effect, so this whole category is the safest lever to lean on harder if you ever want to de-risk the P2W exposure a bit.

## New this round: quests & crown

- **Daily quests**: `/quests` shows 3 fixed daily objectives (mine blocks, collect from generators, earn from mining), each with its own reward, resetting once per real day. Claim with `/quests claim <mine|collect|earn>`.
- **Richest Player crown**: re-evaluated every 10 minutes (config: `crown.check-interval-minutes`). The current holder gets a small &6♛ marker in chat, and the whole server gets a broadcast whenever the crown changes hands. Check who holds it any time with `/crown`.

## New this round: Box Expansion & Referrals

- **Box Expansion**: `/box expand` previews the next depth tier and cost, `/box expand confirm` buys it. This increases box **depth** (more ore layers straight down), not footprint width — that was the deliberate design choice to avoid the real risk I'd flagged earlier: varying each player's box *footprint* would have broken the shared grid-spacing math every other box relies on. Depth is completely independent of that, so it's safe to vary per-player. Config: `box-expansion.tiers`.
- **Referral system**: `/referral <username>` claims a friend's code once. Both sides get a Gems reward (config: `referral.reward-gems`) once the referred player hits either their first Prestige or a playtime threshold (default 1 hour) — whichever comes first.

## New this round: dashboard, NPCs, evolving pickaxes, sound design

- **Live dashboard**: a persistent sidebar scoreboard shows Balance, Gems, Pickaxe Level, Prestige, and Rank at all times, refreshed every second. No menu needed to check your stats.
- **Interactive NPCs**: every box now spawns three stationary villagers — **Shop Keeper** (opens the main menu), **Reset Box**, and **Prestige Master** — so the core loop works by walking up and clicking instead of typing commands. Typed commands (`/box`, `/prestige`) still work identically; the NPCs are an additional, more discoverable path to the same actions. NPCs respawn cleanly on every box rebuild/expansion so they never duplicate.
- **Evolving physical pickaxe**: every player spawns with a Wooden Pickaxe that visually upgrades — Wood → Stone → Iron → Gold → Diamond → Netherite — as their pickaxe level rises (config: `pickaxe-appearance.tiers`). The tool is unbreakable, shows live level/prestige/multiplier in its lore, and gets a cosmetic enchant glow from level 10 onward. This is purely visual — the actual sell-multiplier math is unchanged, now just made visible and satisfying instead of living only as a number in a menu.
- **Sound design throughout**: a quiet varied-pitch "cha-ching" on every ore sale, a bigger celebratory sound + particle burst on Crystal Ore sales, level-up/prestige sounds with full-screen title flashes, a jackpot fanfare broadcast to the whole server on big crate wins, and reward jingles on quests/streaks.
- **Tutorial is now always on-screen**: in addition to chat messages, the current objective shows in a persistent BossBar at the top of the screen (with a progress bar for the mining step) that updates live and disappears on completion — no more losing the instruction in chat scroll.
- **My own addition**: a small ambient particle floats above every NPC every second, so they're visible and inviting from a distance rather than blending into the world.

## New this round: podium, box visiting, lucky blocks, combos, Battle Pass, vote rewards, stats

- **Hall of Fame podium**: three player-head skulls near a spawn point of your choosing (config: `hall-of-fame`) show the top 3 richest players with a floating name/net-worth label, refreshed on the same cadence as the Crown.
- **Box visiting**: `/visit <player>` teleports you to their box. It's read-only by construction — the existing box-ownership checks already block anyone but the owner from mining or placing there, so no new protection code was needed.
- **Lucky Block**: a small chance (config: `lucky-block.chance`) on every single mine for a bonus payout, with a title flash and particle burst. Makes every block a little exciting, not just periodic events.
- **Mining combo**: chain blocks quickly (config: `combo.window-seconds`) and a temporary sell bonus ramps up, resetting if you pause. Kept deliberately unpersisted — it's a moment-to-moment feel mechanic, not a stat worth saving to disk.
- **Battle Pass**: `/battlepass` — a 20-tier season track with free and premium (Gem-purchased) reward lanes. XP comes from quest claims, login streaks, and Prestige — existing trigger points, not new mining hooks — so this stayed additive instead of needing its own tracking layer.
- **Vote rewards**: `/oreforge voted <player>` grants configured rewards. Deliberately built as a command hook (same pattern as Tebex) rather than taking a hard dependency on a vote-listener plugin's API — zero new compile risk, and any vote plugin that can run a server command on vote (Votifier and most alternatives can) works with zero code changes on our side.
- **`/stats [player]`**: lifetime blocks mined, lifetime earnings, crystals sold, login streak, playtime — bragging rights, cheap to add since most of it was already tracked.

## Performance & stability pass this round

You asked to get things "fixed and smoother" — this wasn't more features, it was auditing everything added over the last few rounds under the assumption something was already quietly wrong. Found four real issues:

- **Fixed: two `ConcurrentModificationException` risks in the dashboard.** The scoreboard code iterated `board.getEntries()`/`team.getEntries()` while mutating them in the same loop — whether that throws depends on the exact Bukkit implementation, not worth trusting either way on something running every second for every player. Both loops now iterate a defensive copy.
- **Fixed: the dashboard rebuilt from scratch every second for every online player**, regardless of whether anything changed. Added change-detection that skips the rebuild entirely when nothing did — on a busy server this is the difference between constant Scoreboard-API churn and near-zero cost while idle.
- **Fixed: the NPC ambient particle effect scanned every villager in every loaded chunk of every world, every second** — including ordinary vanilla villagers from any nearby village, not just our 3-per-box NPCs. Now tracks its own spawned entity IDs directly, so the cost is bounded by our own NPC count instead of the whole server's villager population.
- **Fixed: Crown and Podium were independently running the same expensive full-player-scan** (balance + generator value, for every player who's ever joined) on the same schedule — doubling the cost of an already O(players) operation for no reason. Now computed once per cycle and shared, and `/top networth` routes through the same shared method too, so there's one formula instead of three copies.
- **Fixed two small memory leaks**: the Tutorial BossBar and Mining Combo trackers held a map entry per player forever, even after they disconnected — accumulating slowly for the life of the server process on a long-running instance with many players cycling through. Both now clean up on quit.
- **Fixed the biggest one: the box refill task scanned every box ever created, every cycle**, regardless of whether the owner was online — meaning its cost grew with your all-time player count, not your online count, and did real block-scanning work across potentially hundreds of boxes nobody has looked at in months. Now only refills online players' boxes; a returning player's box instead refreshes once, immediately, on login.

## New this round: season resets, podium setup, playtime rewards

- **`/oreforge season reset`**: wipes every known player's Battle Pass progress (online and offline) for a new season. Whether Premium Pass status carries over is configurable (`battle-pass.reset-premium-on-season`, default: reset — matching how most live-service Battle Passes require re-purchase each season).
- **`/oreforge sethalloffame`**: captures your current location as the podium spot and refreshes it immediately, instead of hand-editing `hall-of-fame.x/y/z` in config and waiting for the next cycle.
- **Veteran tag**: a free chat tag (config: `cosmetics.tags.veteran`) that auto-unlocks after 24 hours of playtime — no purchase needed, rewards loyalty rather than spend.
- **Caught while building this**: the playtime-gated tag exposed a real bug in the existing purchase flow — a 0-Gem-cost option would have "purchased" successfully for free regardless of whether the playtime requirement was met, because withdrawing 0 Gems always succeeds. Fixed before it shipped, not after.

## New this round: expanded ranks, multi-crate system, pay-to-progress items

- **Rank ladder expanded from 3 to 8 tiers** (MINER through LEGEND) — see the Monetization section above for the full list and LuckPerms setup. No Java code changed for this — `RankManager` was already config-driven, so this was purely a config + `plugin.yml` permission update.
- **Crate system generalized**: `CrateManager` went from one hardcoded crate type (always Crystal Ore) to supporting any number of named crate types, each with its own weighted reward table mixing Coins/Gems/Crystal Ore, and explicit `jackpot: true` flags per entry instead of inferring rarity from reward size. Shipped with 4 types: Common, Rare, Legendary, and Vote (free, vote-only). The Gem Shop layout is now built dynamically to fit however many are configured, the same pattern already used for the Generator Shop's variable tier count.
- **Vote rewards upgraded**: `/oreforge voted <player>` now gives an online player a Vote Crate key (variable reward, more exciting) instead of a flat amount. Falls back to the original flat Coins/Gems reward if the player is offline, since a physical item can't be delivered to an offline inventory — reliability preserved for the common case, excitement added for the online case.
- **Progression Boosts**: `Level Skip` (+5 pickaxe levels instantly) and `XP Surge` (+500 Battle Pass XP instantly), both Gem-purchased. This is the most direct pay-for-power lever added yet — see the flag in the Monetization section.
- **Audit pass on all of the above**: reward-weight guards (a crate with zero valid weight can't crash the roll), double-fire guards on both new right-click listeners (Level Skip/XP Surge and the generalized crate opener), the pickaxe level cap enforced on Level Skip so it can't push past `pickaxe-upgrade.max-level`, and every new item grant routed through the same overflow-safe "drop at feet if inventory's full" pattern used everywhere else in the plugin. `RankManager` needed zero code changes for 8 ranks instead of 3 — it was already config-driven.

## New this round: rank purchase celebrations, direct-money Mythic Crate, sound pass

- **Fixed a real gap: rank purchases had zero in-game feedback.** Buying VIP/MVP/etc via Tebex silently granted a LuckPerms group and nothing else happened — no sound, no title, no acknowledgment the purchase even worked. `/oreforge rankpurchased <player> <rank name>` is a second delivery command to add alongside the `lp` grant (see the Tebex table below) that gives it an actual moment: title flash, sound, particle burst, and a server-wide announcement thanking them.
- **Mythic Crate — the one item in the whole shop bought directly with real money, no Gems in between.** `/oreforge givecrate <player> <crateId> [amount]` is a general-purpose admin command (works for any crate type, useful for manual grants/compensation too), but it's specifically what makes this possible: a Tebex package that runs it directly, skipping the currency-conversion step entirely.
- **Sound pass across every purchase moment that was missing one.** Generator purchases, Crystal Ore, Boosters, Level Skips, XP Surges, and all crate key purchases now play a confirmation sound the instant you buy them — not just when you later use the item. Added by putting the sound in `GUIListener`'s shared `giveOrDrop()` helper rather than duplicating it across six branches, so it also covers anything added there in the future automatically. Also added to: Battle Pass Premium purchase, cosmetic unlocks (trail/tag/theme), Box Expansion, and both sides of a Referral milestone payout.
- **Caught and fixed while wiring this up**: an early version of the crate-ID tab completion referenced a Guava class (`com.google.common.collect.ImmutableList`) that isn't actually part of this project's dependencies — would have failed to compile. Replaced with the plugin's own crate registry instead, which required giving `OreForgeTabCompleter` a proper reference to the plugin (it previously took none) — a small constructor change, but the kind of thing worth calling out rather than quietly slipping in.

## New this round: rank bonuses pushed higher, purchase visibility

You asked specifically for advantage-driven ranks (not cosmetic-first) and for the numbers to actually pull players toward buying, plus a way for players to *see* that gap rather than stumble into it.

- **Every rank's sell-bonus and slot-bonus increased**, roughly 1.4-1.5x across the board: MINER +10%→+15%, up through LEGEND +200%→+300%. Generator slot bonuses scaled similarly (LEGEND +20→+30). Full current numbers are in the Monetization section and `config.yml`'s `ranks:` list.
- **`/ranks`**: a full ladder comparison — every rank's bonus, slot count, and price, with your current rank and next-available upgrade both called out. This is the actual fix for "players don't buy ranks" being a visibility problem as much as a pricing one.
- **Upsell placed at the moment of friction, not just in a menu**: hitting your generator slot cap now explicitly points at `/ranks` with its own sound cue, and the "Your Rank" button in the main menu shows a live "upgrade to X for +Y%" teaser — clicking it opens the same `/ranks` comparison directly.
- **Added a `price` field to the rank config** (purely informational — actual checkout still happens on Tebex) so `/ranks` and the menu teaser can show real prices without a second, easy-to-desync copy of the price list living in Java code.

## New this round: recurring revenue, endgame depth, FOMO, convenience

Four systems built together after a deliberate "what should we build to make more money" planning pass, rather than just piling on more one-time purchases.

- **Ascension (Prestige II)** — the actual fix for the endgame having nothing left to grind or buy toward once a player hits max Prestige. Running `/prestige` (or clicking the Prestige Master NPC) at max Prestige now seamlessly routes into Ascension instead of a dead-end message — same entry point, no new command needed. Resets Prestige and pickaxe level, grants a large permanent bonus (+50% default, up to 10 levels), and the pickaxe visually shows ascension stars in its name once earned.
- **Weekly Rotating Crate** — a `weekly` crate id that automatically swaps its contents (name, rewards, key material) based on the real-world calendar week, checked hourly so it catches the rollover even on a long-running server, and broadcasts server-wide when it changes. Built by extending `CrateManager` with a `registerDynamicCrateType()` method rather than a parallel system, so the Gem Shop, opener, and tab completion needed zero special-casing.
- **Auto-Collector** — one-time Gem purchase, generators deposit straight to Coins every tick instead of needing manual right-click collection, online or offline. **Caught and fixed a real memory leak while building this**: the ownership check was about to cache every generator owner's full `PlayerData` forever, including offline players who'd never trigger a quit event to clean it up — same failure shape as the Tutorial/Combo leaks fixed earlier. Fixed with a non-caching raw read (`getAutoCollectorRaw`) before it shipped, following the same pattern already established by `getBalanceRaw`.
- **Custom chat tags** — `/cosmetics customtag <text>`: one-time Gem unlock, then free editing after. All color/formatting codes are stripped from player input before storage — the bracket and color wrapper are fixed by the plugin, never player-controlled, so there's no way to inject spam/obfuscated formatting through this field regardless of what someone types.
- **OreForge+ subscription** — the first recurring-revenue system in the plugin. `/oreforge subscription grant <player> [days]` is the Tebex delivery command, designed to fire on *every* renewal, not just the first purchase: each call extends expiry from whichever is later (now, or the current expiry if still active), so early/on-time/slightly-late renewals all just work without double-stacking or leaving a gap, and a failed renewal simply lets it lapse with no separate "cancel" command needed. Grants a permanent +25% sell bonus, a weekly Gems trickle (checked on login, not a global timer), and a chat tag while active.

## New this round: `/oreforge reload` actually reloads everything now

Instead of another feature, this round was a dedicated audit of how everything built so far interacts — and it surfaced something real: **`/oreforge reload` was silently not reloading most of the config.**

- **The gap**: `RankManager`, `GeneratorManager`, `CosmeticManager`, `BattlePassManager`, `CrateManager`, and ore-values/ore-weights (`OreTable`) all parse their config section exactly once, at plugin startup, into structured Java objects. `/oreforge reload` only ever called `plugin.reloadConfig()`, which refreshes the raw config file in memory but never told any of those six to re-read it. Editing rank bonuses, generator prices, cosmetic costs, Battle Pass rewards, crate odds, or ore values and running `/oreforge reload` did **nothing** for any of them — you'd have needed a full server restart the entire time, contradicting the tuning workflow described everywhere else in this README.
- **Fixed**: all six now have a `reload()` method, all wired into `/oreforge reload` in the correct order.
- **Caught a bug in my own fix before it shipped**: the Weekly Rotating Crate's dynamic entry lives in the same map `CrateManager` clears on reload, so a naive fix would have made the weekly crate silently vanish from the Gem Shop after every `/oreforge reload` until the next hourly rotation check happened to run. Fixed by having `WeeklyCrateManager` immediately re-apply itself right after the crate reload, every time.
- **What still needs a restart, on purpose**: box `size`/`gap`/`origin` are excluded deliberately — every existing box's ownership math depends on those exact values, and changing them live would desync already-built boxes from where the plugin expects to find them. The reload message now says so explicitly instead of implying everything is safe to change live.
- **Two smaller bugs caught during the same pass**: Ascension wasn't granting any Battle Pass XP despite being the single hardest achievement in the game (Prestige gives 500 XP; Ascension now gives 2000). And `/cosmetics` would show a fixed-list tag as "active" without mentioning that a custom tag was actually the one showing in chat — it now flags the override explicitly.

## New this round: 6 more systems, including the Auction House

- **Community Goal** — a shared BossBar (not per-player) every online player sees, tracking total blocks/crystals mined server-wide. Hitting the target auto-triggers a real Double Sell event via the existing `EventManager` for everyone, then resets. Makes the server feel like it's playing together, not just alone in private boxes.
- **`/calendar`** — full week-at-a-glance view of login streak rewards, not just today's, with your current day highlighted.
- **Custom Pickaxe Skins** — `/cosmetics pickaxeskin <id>`, a cosmetic material override independent of level. Given Minecraft's fixed set of pickaxe materials, this is necessarily a "reorder which material shows" system rather than genuinely new textures — a real constraint of building this without a resource pack, not an oversight.
- **`/sponsor doublesell`** — any player can pay Gems to trigger Double Sell for the *whole server*, not just themselves. Blocked while another event is already active, so purchases can't overlap or get wasted.
- **`/fuse <amount>`** — Ore Fusion, finally buildable. This was previously blocked because box ore auto-sells instantly with nothing to combine; Crystal Ore already proved items can exist as physical stackable objects outside that loop, so Fusion operates on held Crystal Ore items instead — fuse several at once for an escalating bonus over selling them individually.
- **Auction House** (`/ah`) — the one I said needed its own careful pass, and it got one. Full reasoning is in `AuctionManager`'s javadoc, but the short version: command-driven rather than a GUI (no inventory-click edge cases to reason about at all), the item is removed from the seller's hand *before* the listing object even exists, buying is a single synchronous main-thread operation with no async gap between withdraw/deposit/give/remove, and every currency operation reuses `EconomyManager`'s already-audited methods rather than new code. Generators and Crystal Ore trade safely with zero extra code, since their ownership is assigned at placement time, not baked into the item. The OreForge Pickaxe is explicitly blocked from listing — it's per-player and auto-refreshed, and trading it would create a confusing category of bug not worth allowing in the first place.
- **Caught a real compile-blocking bug before any of this shipped**: `CosmeticsCommand.java` had two `setCustomTag(Player, String[])` methods — an exact duplicate signature left over from an earlier round that was never fully cleaned up. That's a hard compile error, not a runtime bug; would have failed the GitHub Actions build outright. Found and removed during this round's verification pass, along with a stale 3-argument `buildPickaxe()` call left over from the pickaxe-skin changes that would have failed the same way.

## Audit pass: three more bugs found and fixed

A dedicated review of everything built, assuming bugs existed rather than hoping they didn't. Three real ones surfaced:

- **`/ah buy` let you purchase your own listing.** Not an exploit in the buyer's favour — the 5% fee means they'd *lose* money — but a silent trap that would cost someone 5% for nothing. Now blocked, pointing them at `/ah cancel` (which returns the item free) instead.
- **Ore Fusion was the strictly optimal way to *disengage* from the game.** Fusing paid out more than mining crystals normally, while bypassing quests, lifetime stats, and the Community Goal entirely — so the feature meant to reward deeper engagement was actually the best way to skip playing. Fusion now counts as real activity: crystals sold, coins earned, quest progress, and Community Goal contribution all register exactly as if the crystals had been placed and mined.
- **The Community Goal bar updated on every single block break by every player** — string formatting plus a BossBar packet to every online player, thousands of times per second on a busy server, for a bar whose visible numbers barely move per block. Same problem class as the dashboard rebuild fixed earlier, same fix: the counter still increments per block, but the visual refresh moved to a 1-second timer.

Also re-verified across the whole codebase this round: every manager method call resolves to a real method, every `PlayerData` call resolves, every config key read in Java exists in `config.yml`, every `PlayerData` field is both saved and loaded, and every `Bukkit.` usage has its import.

## Commands

| Command | Description | Permission |
|---|---|---|
| `/box` | Opens the main menu | everyone |
| `/box create` | (Re)builds your box | everyone |
| `/box tp` | Teleport to your box | everyone |
| `/box reset` | Force-refill your entire box | everyone |
| `/balance` (`/bal`, `/money`) | Check your money | everyone |
| `/prestige` | Prestige if eligible | everyone |
| `/baltop` | Top 10 richest players | everyone |
| `/gems` | Check your Gems balance | everyone |
| `/gemtop` | Top 10 Gem spenders | everyone |
| `/top prestige\|networth\|playtime` | Additional leaderboards | everyone |
| `/cosmetics` | View/select particle trails, chat tags, box themes | everyone |
| `/cosmetics customtag <text>` (or `clear`) | Set a free-text custom chat tag (one-time Gem unlock) | everyone |
| `/quests` | View today's daily quests | everyone |
| `/quests claim <mine\|collect\|earn>` | Claim a completed quest | everyone |
| `/crown` | See who holds the Richest Player crown | everyone |
| `/ranks` | Compare all 8 ranks side by side, with your next-upgrade highlighted | everyone |
| `/box expand [confirm]` | Preview or purchase the next Box Expansion tier | everyone |
| `/referral <username>` | Claim a friend's referral code | everyone |
| `/calendar` | Full week-at-a-glance login streak reward view | everyone |
| `/sponsor doublesell` | Pay Gems to trigger a server-wide Double Sell event | everyone |
| `/fuse <amount>` | Fuse multiple Crystal Ore for a bonus payout | everyone |
| `/ah sell <price> <coins\|gems> [amount]` | List the item in your hand on the Auction House | everyone |
| `/ah list` / `/ah mylistings` | Browse listings / see only your own | everyone |
| `/ah buy <id>` / `/ah cancel <id>` | Purchase a listing / cancel your own | everyone |
| `/oreforge reload` | Reload config.yml | oreforge.admin |
| `/oreforge give <player> <amount>` | Add balance | oreforge.admin |
| `/oreforge take <player> <amount>` | Remove balance | oreforge.admin |
| `/oreforge givegems <player> <amount>` | Add Gems (Tebex hook) | oreforge.admin |
| `/oreforge takegems <player> <amount>` | Remove Gems | oreforge.admin |
| `/oreforge setlevel <player> <level>` | Force-set pickaxe level | oreforge.admin |
| `/oreforge rebuildbox <player>` | Force-rebuild an online player's box | oreforge.admin |
| `/oreforge event start-double-sell [hours]` | Start a Double Sell event | oreforge.admin |
| `/oreforge event orerain` | Seed bonus ore into every box | oreforge.admin |
| `/oreforge event stop` | End the current event early | oreforge.admin |
| `/oreforge event status` | Check the active event | oreforge.admin |
| `/oreforge voted <player>` | Grant vote rewards (hook a vote plugin to run this) | oreforge.admin |
| `/oreforge sethalloffame` | Set the podium to your current location | oreforge.admin |
| `/oreforge season reset` | Start a new Battle Pass season for everyone | oreforge.admin |
| `/oreforge rankpurchased <player> <rank name>` | Celebrate a Tebex rank purchase (add as a 2nd delivery command) | oreforge.admin |
| `/oreforge givecrate <player> <crateId> [amount]` | Grant a crate key directly — the real-money Mythic Crate hook | oreforge.admin |
| `/oreforge subscription grant <player> [days]` | Grant/renew OreForge+ — the Tebex recurring billing hook | oreforge.admin |

All commands tab-complete. Ops get `oreforge.admin` automatically.

## How to build the plugin (.jar) — no local install needed

**This is the easiest path and the one I'd recommend:** the project includes a GitHub Actions workflow that builds the jar in the cloud for you.

1. Create a free [GitHub](https://github.com) account if you don't have one.
2. Create a new **public or private repository** (any name, e.g. `oreforge-plugin`).
3. On the repo page, click **"Add file" → "Upload files"**, then drag in the entire unzipped `OreForge` folder contents (or drag the whole folder — GitHub preserves the structure) and commit.
4. Go to the **Actions** tab of your repo. A build will already be running (or click "Run workflow" if not).
5. Once it finishes (green checkmark, ~1 minute), click into the run → under **Artifacts**, download **OreForge-BoxTycoon** — that's your `.jar`, ready to upload to Minehut.

Every time you or I change the code and you re-upload, it rebuilds automatically — no software to install, ever.

### Alternative: build locally

If you'd rather build on your own machine, you'll need **Java 21** and **Maven**:

1. Install [Temurin JDK 21](https://adoptium.net/) and [Maven](https://maven.apache.org/download.cgi).
2. Unzip this project, open a terminal in the folder, and run:
   ```
   mvn clean package
   ```
3. Your finished plugin will be at `target/OreForge-BoxTycoon.jar`.

## How to install on Minehut

1. Go to your Minehut server dashboard → **Plugins**.
2. Use **Upload Custom Plugin** and select `OreForge-BoxTycoon.jar`.
3. Restart your server from the panel.
4. Join and run `/box` to test — a box will already be auto-created for you on first join.

## Tuning the economy

Everything is in `config.yml` (also editable from the Minehut file manager after install, under `plugins/OreForge-BoxTycoon/config.yml`):
- `box.*` — box size, depth, spacing, refill speed
- `ore-values` / `ore-weights` — what sells for how much, and how rare it is
- `pickaxe-upgrade.*` — cost curve and multiplier growth
- `prestige.*` — level requirement and bonus per prestige
- `generators.tiers.*` — cost and payout for each generator tier

Adjust these before launch based on playtesting — the defaults are a reasonable starting curve but every community's economy needs tuning after the first week of real data.

## Changelog — fixes in this version

- **Fixed: generators could never be placed.** The "inside your box" boundary check stopped exactly at the walking layer, so any attempt to place a generator was silently rejected. Added 4 blocks of headroom above the walking surface.
- **Fixed: teleport landed you 1 block too high**, causing a small fall on arrival. Corrected to land exactly on the box's top layer.
- **Improved: new players are now auto-teleported into their box** on first join instead of just being told the command.
- **Fixed: Prestige button in the GUI didn't close the menu** after triggering.
- **Added:** `/baltop` leaderboard, `/oreforge` admin toolkit (reload/give/take/setlevel/rebuildbox), and tab completion on all commands.
- **Added:** full P2W monetization layer — Gems currency, LuckPerms-integrated ranks, generator slot caps, gem-only generator tiers, Crystal Ore, and randomized crate keys.
- **Fixed: box griefing gap.** Only generator/crystal placement checked box ownership — any player could walk into someone else's box and place ordinary blocks (obsidian, water, lava). Added a general `BlockPlaceEvent` guard that protects the whole box, not just tagged items.
- **Fixed: dead permission node.** `oreforge.use` existed in `plugin.yml` but wasn't attached to any command, so it did nothing. Now wired to all base commands.
- **Fixed: crate key edge case.** Opening your last crate key left a 0-amount "ghost" item instead of clearing the slot cleanly.
- **Fixed a real duplication exploit.** Generators and Crystal Ore could be placed underground (inside the mineable zone), where a box reset would silently destroy the physical block while leaving the income/sell registry entry behind - letting a player collect income *and* get a duplicate item drop, or a full Crystal Ore payout, for a block that was just plain ore. Fixed at the root by restricting generator/crystal placement to the surface layer only, which no reset path ever touches.
- **Fixed the same bug's second half.** The cosmetic box-theme border (which repaints the box's outer edge on every rebuild) would have silently destroyed a generator/crystal sitting on that edge the same way. It now skips any cell that has one.
- **Fixed several startup-crash risks.** A single corrupted line in `boxes.yml`, `generators.yml`, or `crystals.yml` (e.g. from a crash mid-write or manual editing) would previously prevent the *entire plugin* from enabling. Bad entries are now skipped with a log warning instead.
- **Fixed two `Random` crash risks.** A misconfigured height of 0 in `box-expansion.tiers`, or all-zero `ore-weights`/`crate.weights`, would throw an exception the moment Ore Rain or a box refill ran. Both are now defensively guarded.
- **Fixed a "pay and get nothing" bug.** Every in-game purchase (generators, Crystal Ore, crate keys, boosters) called `addItem()` without checking whether it fit - a full inventory at purchase time silently voided the item while the currency was already spent. All purchases now drop overflow at the player's feet instead.
- **Removed a lag-risk pattern.** Generator/Crystal placement and collection were writing their *entire* save file synchronously on the main thread on every single action - a real stutter risk with several concurrent players. Now relies on the periodic autosave (same tradeoff already used for player balances).

## Suggested Tebex package list

Every rank package should run **two** delivery commands: the LuckPerms grant, and the celebration hook (`oreforge rankpurchased`) so the purchase actually feels like something in-game instead of silently applying.

| Package | Price | Delivers |
|---|---|---|
| MINER Rank | $2.99 | `lp user {player} parent add miner` **+** `oreforge rankpurchased {player} MINER` |
| PROSPECTOR Rank | $7.99 | `lp user {player} parent add prospector` **+** `oreforge rankpurchased {player} PROSPECTOR` |
| VIP Rank | $14.99 | `lp user {player} parent add vip` **+** `oreforge rankpurchased {player} VIP` |
| EXCAVATOR Rank | $24.99 | `lp user {player} parent add excavator` **+** `oreforge rankpurchased {player} EXCAVATOR` |
| MVP Rank | $39.99 | `lp user {player} parent add mvp` **+** `oreforge rankpurchased {player} MVP` |
| TYCOON Rank | $59.99 | `lp user {player} parent add tycoon` **+** `oreforge rankpurchased {player} TYCOON` |
| BARON Rank | $89.99 | `lp user {player} parent add baron` **+** `oreforge rankpurchased {player} BARON` |
| LEGEND Rank | $129.99 | `lp user {player} parent add legend` **+** `oreforge rankpurchased {player} LEGEND` |
| 500 Gems | $4.99 | `oreforge givegems {player} 500` |
| 1,200 Gems | $9.99 | `oreforge givegems {player} 1200` |
| 3,000 Gems | $19.99 | `oreforge givegems {player} 3000` |
| **Mythic Crate Bundle** | $9.99 | `oreforge givecrate {player} mythic 1` — sold **directly for real money**, bypasses Gems entirely |

Crystal Ore, the Common/Rare/Legendary crates, Boosters, Level Skips, XP Surges, and gem-tier generators are bought **in-game with Gems** via the Gem Shop / Generator Shop — you don't need separate Tebex listings for those, just make sure players can earn/buy Gems. The Mythic Crate is the one exception: it's deliberately kept out of the Gem Shop and sold as its own direct-purchase Tebex package instead, since you asked for something that goes straight from real money to reward with no Gems step in between.

## Suggested next steps
- Add a leaderboard split by Gems too — already done: `/gemtop` ranks top Gem spenders alongside `/baltop` for Coins.
- **Box resets are already generator-safe**: `/box reset` only refills the mining layers below the walking surface — generators and Crystal Ore live in the headroom above it, so they're never touched. No confirmation step needed.
- Watch your free-to-paid conversion and day-7 retention after launch — if retention drops sharply, that's a signal the P2W gap is too wide and the multipliers/costs in `config.yml` need softening.
- If you outgrow the free plan (24/7 uptime, more player slots), that's your signal the model is working — reinvest a slice of Tebex revenue into the upgrade.
