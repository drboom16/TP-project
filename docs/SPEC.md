# Blitz Defence — MVP spec

> Draft for the four-person dev team · 12 December 2026. Items marked \* are proposals added
> to fill gaps in the requirements. Every number here is encoded once in
> [`GameConfig.java`](../backend/src/main/java/com/blitzdefence/config/GameConfig.java) and
> served at `GET /api/config`.

## The game

It is the Blitz, 1940–41. German bombers fly up a single corridor (the Thames) towards your
base. Five defence lines stand in the way, each with slots for British anti-aircraft guns.
Behind the base you run the farms, mines and mills that keep those guns supplied. A pixel-art
tower defence in the style of BTD, with KIOMET-like colours.

Each turn has two phases:

- **Build**: construct, upgrade, sell or repair, with no time limit.
- **Wave**: bombers attack and guns fire automatically. Afterwards, buildings produce and
  maintenance is paid.

Win by surviving wave 10, then carry on in endless mode. Lose when base HP reaches 0.

## Rules

- **Defence lines\***: each has 100 HP and 4 gun slots. The base has 100 HP and no slots.
- **Attacks\***: a bomber flies to the front standing line (or the base), drops its bombs once
  and leaves.
- **Destroyed lines**: cannot be used again; their guns are sold automatically for 50% of
  what was spent.
- **Starting stock\***: 1,000 gold, 2,000 steel, 1,000 coal, 500 food.
- **Shortages\***: a gun whose coal upkeep cannot be paid sits out the next wave. A building
  whose food upkeep cannot be paid produces nothing. Farms produce 25% when coal stock is 0.
- **Turn order\***: farms produce; other buildings pay food and produce; then guns pay coal.
- **Ammunition\***: no per-shot cost in the MVP — coal upkeep per turn covers it.
- **Repair**: 1 HP on the base or a standing line costs 10,000 of each resource.

## Starting numbers

Power scaling increases by a percentage as levels increase, for simplicity.

### Bombers

| Type | Aircraft | HP\* | Bomb damage\* | Speed (tiles/s)\* | Power |
| --- | --- | --- | --- | --- | --- |
| Light | Dornier Do 17 | 20 | 5 | 0.75 | 1 |
| Standard | Heinkel He 111 | 40 | 10 | 1 | 2 |
| Heavy | Dornier Do 217 | 150 | 20 | 1.25 | 7 |

### Guns

No area damage. Guns target the bomber furthest along the corridor\*.

| Type | Gun | Damage | Reload | Range (tiles)\* | Cost (steel) | Upkeep (coal) |
| --- | --- | --- | --- | --- | --- | --- |
| Light | Bofors 40 mm | 1 | 0.5 s | 2 | 200 | 20 |
| Standard | QF 3.7-inch | 10 | 3 s | 4 | 750 | 100 |
| Heavy | QF 4.5-inch | 25 | 6 s | 6 | 4,000 | 750 |

### Buildings

Steelworks and mines produce steel/coal; gold refineries produce gold; farms produce food to
maintain plants. Gold buys buildings. Coal keeps guns alive.

| Building | Produces per turn | Cost (gold) | Upkeep per turn |
| --- | --- | --- | --- |
| Farm | 1,000 food | 100 | None |
| Coal mine | 1,000 coal | 100 | 25 food |
| Steel mill | 1,000 steel | 300 | 25 food |
| Gold refinery | 1,000 gold | 300 | 25 food |

### Upgrades and selling

Upgrades are paid in the same resource as construction. Selling returns 50% of total spent.

| Upgrade | Effect per level | Levels | Cost |
| --- | --- | --- | --- |
| Plant efficiency | Output ×1.25, upkeep ×1.15 | 5 | 30% of total spent on that building |
| Crew training | Reload time ×0.85 | 3 | 40% of total spent on that gun |
| Improved munitions | Damage ×1.2 | 2 | 40% of total spent on that gun |

### Waves

| Wave | Light | Standard | Heavy | Total power |
| --- | --- | --- | --- | --- |
| 1 | 4 | 0 | 0 | 4 |
| 2 | 4 | 1 | 0 | 6 |
| 3 | 4 | 2 | 0 | 8 |
| 4 | 2 | 4 | 0 | 10 |
| 5 | 2 | 2 | 1 | 13 |
| 6 | 4 | 6 | 0 | 16 |
| 7 | 2 | 2 | 2 | 20 |
| 8 | 5 | 3 | 2 | 25 |
| 9 | 6 | 5 | 2 | 30 |
| 10 | 6 | 5 | 3 | 37 |

From wave 11, total power rises 10% per wave (rounded up). Pick random bomber types that fit
the remaining power until it is used up.

## Interface

The play view is the countryside battlefield in the frontend (`frontend/src/map/campaign.ts`),
not the five-line corridor. The numbers in this document are unchanged and still live in
`GameConfig.java`.

- **Top bar**: gold, steel, coal, food, wave number and base HP.
- **Centre**: 32×18 map, road, river, guns and plants on grass, London at the end of the road.
- **Bottom panel**: build, upgrade, sell and repair for whatever is selected, with costs.
- **Controls**: Start wave, pause and 2× speed. A game-over screen offers restart.

## Milestones

1. **Playable skeleton**: one gun type shoots one bomber type, placeholder art.
2. **Full loop**: economy, all units and ten waves work together.
3. **MVP**: upgrades, selling, repair, endless mode, art and balancing.

## Left out of the MVP

Research tree, hard mode, random events, stealth, resistant or ranged enemies, repair towers.

## Balance points to check in playtesting

- **Heavy gun value**: ~960 steel per point of DPS vs 225 (standard) and 100 (light). Range
  may not justify it.
- **Gold**: 1,000/turn vs costs of 100–300 is not rare — try 250/turn if money feels too easy.
- **Bomber speeds**: as written the heavy is fastest; swap light/heavy for the usual
  fast-weak / slow-tough pairing if desired.
- **Bofors reload**: 120 rpm = 0.5 s (this draft uses 0.5 s).
- **Repair**: at 10,000 of each resource per HP, players will rarely use it.
