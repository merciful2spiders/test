# Crown and Banner MVP Roadmap

This roadmap turns the full civilization-simulation concept into a sequence that can be built, tested, and played without waiting for the entire grand strategy layer.

## Phase 0: Project Baseline

Goal: Make the mod compile on the chosen NeoForge version.

Tasks:

- Create a NeoForge MDK project.
- Use mod id `crownandbanner`.
- Port prototype classes away from Fabric APIs.
- Add server config for simulation intervals, region size, and spawn radii.
- Add basic logging categories for territory, factions, simulation, squads, and battles.

Definition of done:

- Mod loads on a dedicated server and single-player integrated server.
- A debug command can print the current region key and territory owner.

## Phase 1: Territory Ownership

Goal: Chunks belong to claimable regions that persist across saves.

Tasks:

- Implement `TerritoryKey`.
- Implement versioned `TerritoryRegion` NBT.
- Implement dimension-level `TerritoryManager`.
- Expose keyed region iteration for simulation.
- Add commands:
  - `/cab territory info`
  - `/cab territory claim <faction>`
  - `/cab territory release`
  - `/cab territory contest <faction>`

Definition of done:

- Regions can be claimed, contested, saved, loaded, and inspected.
- Capture progress is multi-stage and persists after restart.

## Phase 2: Factions

Goal: Villagers, pillagers, and players exist as simulation factions.

Tasks:

- Implement `FactionManager`.
- Register starter factions.
- Track faction color, power, hostility, and known territory count.
- Add simple faction relation data.
- Add `/cab faction list` and `/cab faction info <id>`.

Definition of done:

- Villager and pillager territories can be distinguished.
- Pillagers are hostile to villagers and player settlements by default.

## Phase 3: Village And Outpost Seeding

Goal: Existing world structures become settlement anchors.

Tasks:

- Detect villages and pillager outposts when chunks load or through periodic scanning.
- Create settlement records.
- Claim nearby regions around each settlement.
- Store settlement tier, population, food, security, and damage.

Definition of done:

- Existing villages claim villager territory.
- Pillager outposts claim pillager territory.
- Claimed territory survives save/load.

## Phase 4: Strategic Pillager Pressure

Goal: Pillagers attack weak village borders without player involvement.

Tasks:

- Add low-frequency strategic tick scheduler.
- Score neighboring villager regions by weakness and distance.
- Start conflicts by marking regions contested.
- Resolve unloaded conflicts with `OfflineBattleResolver`.
- Spawn physical squads only when players are nearby.

Definition of done:

- Pillager territory can expand into village territory while the player is elsewhere.
- Nearby conflicts become visible battles with limited spawned units.

## Phase 5: Village Capture State

Goal: Captured villages visually and mechanically change.

Tasks:

- Add occupation state to settlements.
- Reduce population and morale after capture.
- Mark damaged structure flags.
- Place faction banners or control markers at command points.
- Spawn hostile patrols in occupied territory.

Definition of done:

- A captured village is visibly and mechanically different from a normal village.
- Occupied territory can later be contested again.

## Phase 6: Recruitable Villagers

Goal: Players can recruit villagers into military units.

Tasks:

- Add recruit interaction or command item.
- Map professions to default roles:
  - Farmer: militia or spearman
  - Fletcher: archer
  - Armorer/weaponsmith/toolsmith: heavy infantry
  - Cleric: support
  - Mason: shield infantry
- Let equipped weapons override default role.
- Persist unit level, kills, battles survived, rank, traits, and death.

Definition of done:

- Player can recruit a villager, save/load the world, and keep that unit's history.
- Recruits can permanently die.

## Phase 7: Squad Commands

Goal: Player recruits can be organized into practical squads.

Tasks:

- Implement squad records.
- Choose leader-based movement.
- Add commands or UI for:
  - Follow
  - Hold
  - Patrol
  - Defend
  - Attack
  - Retreat
- Add formations:
  - Line
  - Column
  - Defensive ring

Definition of done:

- A squad follows the player in formation.
- The squad can hold a position and defend an area.
- Pathfinding load remains bounded by leader-driven movement.

## Phase 8: First Playable Loop

Goal: The core fantasy works end to end.

Playable loop:

1. Villages and pillagers claim territory.
2. Pillagers attack a nearby village region.
3. The player recruits villagers.
4. The player commands a squad to defend or counterattack.
5. The battle updates territory capture progress.
6. Ownership changes after sustained control.
7. The world persists the result.

Definition of done:

- A village can be conquered or defended through a mix of simulation and player action.
- The player can leave, return, and see the world has continued changing.

## Post-MVP Expansion

Add these only after the first playable loop feels solid:

- Settlement growth tiers
- Roads and trade disruption
- Refugees and migration
- Rebuilding ruined settlements
- Diplomacy
- Economy
- Siege engines
- Elite units
- Named commanders
- Kingdom politics
- Dynamic history journal
- Client-side map overlay

