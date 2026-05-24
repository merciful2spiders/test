# Crown and Banner Architecture

Crown and Banner is a persistent civilization simulation mod for Minecraft Java Edition. The player is not the center of the simulation; factions keep expanding, fighting, weakening, rebuilding, and collapsing through a layered world model that can run while chunks are unloaded.

## Version And Loader Target

Target NeoForge first. The prototype files currently use Fabric-style APIs, so they should be ported before they are treated as production code.

As of May 24, 2026, public version listings show Minecraft Java 26.1.2 as the latest full release, while 26.2 exists as snapshots. Treat "1.26.2" as "26.2 or the matching NeoForge build once released" unless the project intentionally targets a snapshot.

## Design Pillars

- World-first simulation: Factions act without requiring nearby players.
- Layered fidelity: Nearby conflicts use real entities; distant conflicts use statistical simulation.
- Chunk-region territory: Territory is represented by packed region keys built from chunk coordinates.
- Durable history: Territories, settlements, squads, and battles leave persistent records.
- Modular systems: Territory, factions, settlements, squads, battles, AI, simulation, and persistence stay separated.

## Core Runtime Layers

### 1. Territory Layer

Responsible for claimable chunk-based regions.

Data per region:

- Owner faction id
- Settlement id, if any
- Population
- Morale
- Stability
- Food supply
- Military strength
- Prosperity
- Danger level
- Active conflict id
- Structure flags
- Occupation/capture progress

Early MVP can start with owner, contested faction, capture progress, danger, and settlement id. The rest can be added without changing the core lookup model.

### 2. Faction Layer

Responsible for faction identity, diplomacy, strategic resources, war state, and AI goals.

Initial factions:

- `villagers`
- `pillagers`
- `player`

Future factions should be data-driven:

- Kingdoms
- Mercenaries
- Bandits
- Necromancers
- Independent towns

### 3. Strategic Simulation Layer

Runs at low frequency, not every entity tick.

Main responsibilities:

- Score neighboring territories for expansion or defense.
- Allocate abstract armies.
- Mark regions as threatened or contested.
- Resolve distant battles statistically.
- Spawn physical squads only near players.
- Update morale, supplies, occupation, and losses.

Recommended cadence:

- Every server tick: small queues only.
- Every 10 seconds: active conflict simulation.
- Every 1-5 minutes: faction strategic planning.
- Every Minecraft day: settlement growth, migration, rebuilding, economy.

### 4. Settlement Layer

Settlements are persistent anchors that can own and shape territory.

Stages:

1. Camp
2. Outpost
3. Village
4. Fortified town
5. Fortress

Growth inputs:

- Population
- Food
- Stability
- Prosperity
- Nearby resources
- Road/trade access
- Danger level
- Recent battle damage

Growth outputs:

- Walls
- Watchtowers
- Barracks
- Better guards
- Resource production
- Elite troop unlocks
- Repair/rebuild activity

Use staged structure placement or schematic/template replacement. Avoid simulating villagers placing individual blocks in real time.

### 5. Squad Layer

Squads are player-commandable groups and faction military units.

Architecture:

- One squad leader owns pathfinding.
- Members follow formation offsets from leader.
- Commands are stored at squad level.
- Individual NPC AI is limited to local combat, spacing, and survival.

Commands:

- Follow
- Hold position
- Patrol
- Defend area
- Attack target
- Retreat

Formations:

- Line
- Column
- Defensive ring

### 6. Battle Layer

Battles bridge the abstract and physical worlds.

Nearby battle:

- Spawn limited squads.
- Use normal Minecraft combat with custom goals.
- Track casualties and morale.
- Feed results back into the territory conflict.

Distant battle:

- Resolve by strength, morale, terrain, fortification, supply, leadership, and randomness.
- Store losses, progress, and battle history.
- Do not spawn entities.

### 7. Persistence Layer

Use dimension-level saved data for simulation state.

Persist:

- Territories
- Factions
- Settlements
- Squads and named units
- Abstract armies
- Active conflicts
- Historical events

Do not persist thousands of inactive NPC entities. Persist abstract units and spawn physical entities only when player proximity requires it.

## MVP Gameplay Loop

1. Villages and pillager outposts claim nearby regions.
2. Pillagers periodically scout and contest weak village border regions.
3. Contested regions either spawn nearby battles or resolve statistically.
4. Capture requires repeated progress, not instant ownership transfer.
5. Captured villages become occupied pillager territory.
6. Players recruit villagers into squads.
7. Player squads can defend or attack regions and influence simulation outcomes.

## Existing Prototype Notes

The zip files contain useful seeds, but they are not yet NeoForge-ready.

Good foundations:

- Packed `TerritoryKey` region identifiers.
- Primitive-key territory map.
- Persistent territory records.
- Offline combat resolver.
- Separation between spawn events and simulation.

Issues to fix before production:

- Fabric APIs must be ported to NeoForge.
- `SiegeSimulationManager.buildKey` is a placeholder and always returns `Long.MIN_VALUE`.
- `TerritoryManager.allRegions()` only exposes values, but simulation needs keyed entries.
- Capture progress mutation should use explicit methods instead of repeated tick calls.
- Region data is too thin for the full design and should become versioned NBT.
- Faction strength must come from settlements, armies, and supplies, not only a stored `power` integer.

## Suggested Java Package Layout

```text
com.crownandbanner
  CrownAndBannerMod
  territory
    TerritoryKey
    TerritoryRegion
    TerritoryManager
    TerritorySavedData
  faction
    Faction
    FactionManager
    DiplomacyState
    FactionAiController
  settlement
    Settlement
    SettlementManager
    SettlementTier
    SettlementGrowthSystem
  simulation
    SimulationEngine
    StrategicTickScheduler
    OfflineBattleResolver
    Conflict
    ConflictManager
  squad
    Squad
    SquadMember
    SquadCommand
    SquadFormation
    SquadManager
  unit
    RecruitableUnitData
    UnitRole
    UnitTrait
    UnitHistory
  event
    BattleStartedEvent
    TerritoryCapturedEvent
    SquadSpawnRequest
  client
    TerritoryOverlayRenderer
    CommandHud
```

## Performance Rules

- Never give every NPC full strategic AI.
- Never spawn distant armies.
- Never tick all territories every server tick.
- Use dirty queues and scheduled batches.
- Use abstract army records outside player range.
- Cap physical squad spawns per conflict.
- Store history as compact event records, not verbose logs.

