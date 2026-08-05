# SPEC: client-authoritative-pattern-placement
# version: 2.0.0
# supersedes: CLIENT_DRIVEN_PATTERN_SPEC.md (v1, hybrid validate model)
# target: 1.7.10 / Forge / GTNH
# audience: implementation (machine-oriented, minimal prose)

## 0. MODEL_CHANGE

```
v1_model: client_calculates -> server_recomputes_floodfill_to_validate -> server_places
v2_model: client_calculates -> server_bounds_checks_only -> server_places_via_forge_event_pipeline
```

```
REMOVED_FROM_SERVER:
  - flood_fill_recomputation
  - pattern_sampling
  - noise_evaluation
  - shape/area validation of any kind
  - palette_state re-derivation beyond index bounds

RETAINED_ON_SERVER (non-negotiable, see SEC.1):
  - packet size/count bound check
  - palette index bounds check (0 <= idx < paletteSize)
  - rate limit / packet-per-tick cap
  - distance/range check (anti-teleport-place)
  - dimension + Y bound check (0..255 or configured)
  - routing every placement through BlockEvent.PlaceEvent (Forge)
  - item/resource consumption (non-creative)
```

```
RATIONALE_FOR_RETAINED_SET:
  packet_size/rate      -> DoS prevention, not shape validation
  palette_index_bounds  -> array OOB prevention, O(1), not shape validation
  distance/range        -> prevents packet replay from arbitrary player position
  dimension/Y bound      -> prevents crash/corruption from malformed coords
  PlaceEvent routing     -> REQUIRED for compat with claim/protection mods
                            (FTB Utils, GriefPrevention-analogues, etc.)
                            this is not "questioning the pattern" - it is
                            using the same pipeline vanilla placement uses.
                            bypassing it = universal claim-bypass exploit.
  item_consumption       -> survival-mode economy integrity
```

---

## 1. WIRE_PROTOCOL

### 1.1 Packet: PacketPlacePatternBlocks (C->S)

```
field             type      encoding                notes
-----             ----      --------                -----
startPos          BlockPos  varint x,y,z             absolute world coords
side              byte      0-5                      face clicked
dimensionId       int       vanilla dim id           sanity check only
paletteVersion    short     incrementing counter     see 1.3
placementCount    varint    <= MAX_BLOCKS_PER_PACKET
placements[]      array     see 1.2
```

### 1.2 BlockPlacement (repeated struct, packed)

```
field       type    range       encoding
-----       ----    -----       --------
dx          byte    -128..127   relative to startPos
dy          byte    -128..127   relative to startPos
dz          byte    -128..127   relative to startPos
paletteIdx  byte    0..26       index into wand's 27-slot palette
```

```
size_per_entry_bytes: 4
MAX_BLOCKS_PER_PACKET: 1000   # wand tier may lower this, never raise
max_packet_payload_bytes: ~4000 + header (~20)
```

NOTE: dx/dy/dz as signed byte caps effective reach to [-128,127] per axis
relative to startPos. If a pattern's flood-fill can legitimately exceed
this (large wand tiers), widen to short (2 bytes) and re-budget
MAX_BLOCKS_PER_PACKET downward, or chunk into multiple packets
(see 1.4). Do not silently truncate.

### 1.3 paletteVersion (anti-TOCTOU)

```
purpose: detect palette mutation between client-calc and server-receipt
client:
  - reads paletteVersion from wand NBT at calc time
  - embeds it in packet
server:
  - compares packet.paletteVersion == wand.NBT.paletteVersion
  - mismatch -> reject entire batch (atomic, no partial placement)
  - client should recalculate + resend on rejection (no auto-retry loop
    without user action, to avoid packet storms)
mutation_triggers (client increments version):
  - PacketSyncPalette received/applied
  - GUI palette edit committed
```

### 1.4 Chunking (packets > MAX_BLOCKS_PER_PACKET)

```
if client_calculated_count > MAX_BLOCKS_PER_PACKET:
  split into ceil(count / MAX_BLOCKS_PER_PACKET) packets
  each packet independently bounds-checked and placed
  each packet uses same paletteVersion
  no cross-packet transactionality required (partial success acceptable
  across packets, NOT acceptable within a single packet)
```

---

## 2. SERVER_VALIDATOR

### 2.1 Class: PatternPlacementValidator

```java
class PatternPlacementValidator {
    // returns rejection reason or null if passed
    ValidationResult validate(EntityPlayerMP player, ItemStack wand,
                               PacketPlacePatternBlocks packet);
}

enum ValidationResult {
    OK,
    REJECT_PACKET_TOO_LARGE,
    REJECT_RATE_LIMITED,
    REJECT_PALETTE_INDEX_OOB,
    REJECT_PALETTE_VERSION_MISMATCH,
    REJECT_OUT_OF_RANGE,
    REJECT_DIMENSION_MISMATCH,
    REJECT_Y_BOUND,
    REJECT_INSUFFICIENT_RESOURCES  // non-creative only
}
```

### 2.2 Check order (fail-fast, cheapest first)

```
1. packet.placementCount <= MAX_BLOCKS_PER_PACKET      (O(1))
2. rate_limiter.tryAcquire(player)                     (O(1))
3. packet.paletteVersion == wand.paletteVersion         (O(1))
4. distance(player.pos, packet.startPos) <= wand.range  (O(1))
5. packet.dimensionId == player.dimension               (O(1))
6. for each placement:
     paletteIdx in [0,26] AND palette.slot[idx] non-empty (O(n))
     y = startPos.y + dy in [0,255]                       (O(n))
7. if !player.creative: verify inventory has required
   items per aggregated paletteIdx counts                 (O(n))
```

Explicitly absent from this list: any recomputation of flood-fill,
noise function, or "is this shape valid" check. Position validity is
bounded only by range+dimension+Y, not by shape.

### 2.3 Placement execution

```java
int placeBlocks(EntityPlayerMP player, ItemStack wand,
                 PacketPlacePatternBlocks packet) {
    for (BlockPlacement p : packet.placements) {
        BlockPos pos = packet.startPos.add(p.dx, p.dy, p.dz);
        PaletteEntry entry = wand.palette.slot[p.paletteIdx];
        BlockEvent.PlaceEvent event = new BlockEvent.PlaceEvent(
            new BlockSnapshot(world, pos, entry.block, entry.meta),
            existingBlockAt(pos), player);
        MinecraftForge.EVENT_BUS.post(event);
        if (event.isCanceled()) continue; // protection mod denied
        world.setBlock(pos, entry.block, entry.meta, UPDATE_FLAGS);
        consumed++;
    }
    batchNotifyNeighbors(packet.placements); // deferred, see 2.4
    if (!player.creative) consumeInventory(player, consumed_by_idx);
    return consumed;
}
```

### 2.4 Update batching (perf, GTNH TPS concern)

```
UPDATE_FLAGS: suppress per-block neighbor notify + lighting recalc
after_loop: single batched relight + neighbor notify pass over the
            bounding box of all placed positions
rationale: 1000 individual notify/relight calls in one tick is a
           measured lag source on loaded GTNH servers; batch it.
```

---

## 3. CLIENT_CALCULATION

### 3.1 Unchanged from v1 spec (worker reused, not modified)

```
PatternWandWorker (runs on client only, "isRemote" branch permanent)
  .getPatternBlockPositionList(startPos, side, pattern, palette, noiseOffset)
  -> LinkedHashMap<BlockPos, PaletteEntry>
```

### 3.2 Noise mode determinism note (must resolve before impl)

```
EnumNoiseMode.WORLD reads world seed for coordinate-locked noise.
ACTION_REQUIRED: verify client World.getSeed() == server World.getSeed()
  on target server config. If NOT guaranteed synced:
    -> do not rely on client recomputing seed-derived offset independently
    -> client computes offset once, embeds resolved offset value in
       packet (extend header: int noiseOffsetX, noiseOffsetY used),
       server has zero reason to check it since server does not
       resample noise (see 0.1 REMOVED_FROM_SERVER), field is purely
       informational/for logging, not validated.
```

### 3.3 Palette index resolution

```
client sends paletteIdx (wand's local 27-slot array index), NOT blockId
string. client and server MUST agree on slot ordering; ordering is
authoritative from wand NBT (server-side source of truth), client reads
same NBT via existing sync (PacketSyncPalette) so ordering is inherently
consistent as long as paletteVersion check (1.3) passes.
```

---

## 4. PLAYER-AUTHORED PATTERNS (design goal, promoted from "future" to core)

### 4.1 Pattern definition schema (client-side only, never touches server)

```json
{
  "schemaVersion": 1,
  "id": "string, unique, namespaced e.g. \"fabian:my_layers\"",
  "displayName": "string",
  "type": "grid | noise | gradient_noise | random | composite | scaled",
  "params": {
    "...": "type-specific, see 4.2"
  }
}
```

### 4.2 Type-specific params (client interprets, instantiates matching
   IPlacementPattern subclass; server never parses this file)

```
grid:            { "tileWidth": int, "tileHeight": int, "mode": "checker|stripe|frame|diagonal" }
noise:            { "frequency": float, "octaves": int, "seed": long }
gradient_noise:   { "frequency": float, "octaves": int, "seed": long }
random:           {}
scaled:           { "wraps": "<pattern id>", "scale": int(1-16) }
composite:        { "a": "<pattern id>", "b": "<pattern id>", "mode": "string, blend fn id" }
```

### 4.3 Loading

```
location: config/betterbuilderswands/patterns/*.json  (client-side dir)
load_time: client startup + hot-reload on keybind (dev QoL)
validation: schemaVersion check, type enum check, param range check
            (all client-side; malformed file -> log + skip, never crash)
server_involvement: NONE. server has no pattern registry, no knowledge
                     of pattern ids, no need to validate pattern shape
                     because server never receives a pattern id — only
                     final resolved (pos, paletteIdx) pairs (see 1.2).
```

```
IMPLICATION: this is what makes "fully player-designed rules" actually
free — since the server treats section 1.2 payloads as opaque position
lists regardless of what client-side logic produced them, arbitrary
player-authored pattern code requires zero server-side trust extension
beyond what's already specified in SEC.1. New pattern types never
require a server patch or restart.
```

---

## 5. SECURITY (SEC)

### SEC.1 Threat model (restated for v2)

```
trust_boundary:
  client: fully trusted for SHAPE (which positions, in what order,
          what pattern produced them)
  server: fully trusted for STATE (what blocks exist, what player owns,
          what protection mods allow, inventory contents)

invariant: server never trusts client for anything in the STATE
           category. server never re-derives anything in the SHAPE
           category (that would defeat the purpose of this spec).
```

### SEC.2 Explicitly accepted residual risk

```
risk: client can place any shape within [range, dimension, Y-bound,
      packet-size] constraints, including shapes a flood-fill from
      startPos would never have produced server-side (e.g. disjoint
      regions, positions not touching the clicked face's material).
accepted_because: goal is player-authored placement rules; restricting
      shape server-side is in direct tension with that goal. this is a
      product decision, not an oversight.
mitigated_by: range cap + packet size cap bound the *blast radius* of
      a malicious/buggy client, even though shape itself is untrusted.
NOT_mitigated: a modified client can place blocks in a pattern the
      wand's own UI would never generate. this is accepted risk per
      above. protection mods (SEC via PlaceEvent, see 2.3) remain the
      backstop against grief regardless of shape legitimacy.
```

### SEC.3 What server still refuses, unconditionally

```
- OOB palette index (crash prevention, not shape policing)
- out-of-range placement (anti long-distance exploit)
- placement denied by protection-mod PlaceEvent listener
- placement when inventory insufficient (non-creative)
- packet exceeding size/rate caps (DoS)
```

---

## 6. FILE_CHECKLIST (delta from v1)

```
CREATE:
  PacketPlacePatternBlocks.java   (byte-packed struct, see 1.1/1.2)
  PatternPlacementValidator.java  (see 2.1/2.2, NOT flood-fill based)
  PatternRegistry.java            (client-only, loads 4.1 JSON defs)

MODIFY:
  ItemPatternWand.java            (client calc + chunked send, 1.4)
  BetterBuildersWandsMod.java     (register packet)
  PatternWandWorker.java          (confirm client-only usage; strip any
                                    remaining server-side call sites)

DELETE (after parallel-test period, per migration path):
  any server-side flood-fill re-validation code path from v1 draft
  (never implement it if starting fresh from this spec)

DO_NOT_TOUCH:
  GradientNoisePattern.java
  PatternPalette.java (matches()/pickByThreshold() still used client-side)
  BlockItemResolver.java
```

---

## 7. OPEN_ITEMS (must resolve before Phase 1 code)

```
1. World.getSeed() sync guarantee on target server -> confirms/kills 3.2
2. dx/dy/dz byte range sufficiency for largest wand tier -> confirms 1.2
   struct size, or triggers short-width variant
3. rate limiter policy (packets/sec/player) -> pick value, GTNH servers
   are often under load, be conservative (e.g. 4/sec)
4. UPDATE_FLAGS exact bitmask for 1.7.10 setBlock to suppress relight/
   notify safely without breaking piston/redstone-adjacent edge cases
```

---
END SPEC
