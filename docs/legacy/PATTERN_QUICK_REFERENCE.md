# Pattern Quick Reference Card

**Location:** `config/betterbuilderswands/patterns/*.json`

## Basic Template

```json
{
  "schemaVersion": 1,
  "id": "yourname:pattern_name",
  "displayName": "Display Name",
  "type": "TYPE_HERE",
  "params": { }
}
```

---

## Pattern Types & Parameters

### Grid (`"type": "grid"`)
```json
"params": {
  "tileWidth": 2,        // 1-16
  "tileHeight": 2,       // 1-16  
  "mode": "checker"      // checker, stripe, frame, diagonal
}
```

### Noise (`"type": "noise"`)
```json
"params": {
  "frequency": 0.25,     // 0.0-1.0 (higher = more speckled)
  "octaves": 3,          // 1-8 (more = more detail)
  "seed": 12345          // optional
}
```

### Gradient Noise (`"type": "gradient_noise"`)
```json
"params": {
  "frequency": 0.05,     // 0.0-1.0 (lower = smoother)
  "octaves": 3,          // 1-8 
  "seed": 12345          // optional
}
```

### Random (`"type": "random"`)
```json
"params": {
  "seed": 42069          // optional
}
```

### Scaled (`"type": "scaled"`)
```json
"params": {
  "wraps": "pattern:id", // pattern to scale
  "scale": 2             // 1-16
}
```

### Composite (`"type": "composite"`)
```json
"params": {
  "a": "pattern:base",   // base pattern
  "b": "pattern:overlay", // overlay pattern
  "mode": "50",          // 0-100 or "overlay"
  "seed": 88888          // optional
}
```

---

## Common Values

**Frequency (noise patterns):**
- `0.05` = Large smooth blobs
- `0.15` = Medium patches
- `0.25` = Fine speckles

**Octaves (noise patterns):**
- `1-2` = Smooth
- `3-4` = Balanced (recommended)
- `5+` = Very detailed

**Grid Modes:**
- `"checker"` = Alternating
- `"stripe"` = Horizontal bands
- `"frame"` = Border with center
- `"diagonal"` = Diagonal lines

**Composite Mode:**
- `"0"` = 100% base
- `"50"` = 50/50 blend
- `"100"` = 100% overlay

---

## Load Order

Use filename prefixes for dependencies:
```
a_base_pattern.json       ← Loads first
b_uses_base.json          ← Can reference a_*
```

---

## Quick Recipes

**Checkerboard:**
```json
{"type":"grid","params":{"tileWidth":2,"tileHeight":2,"mode":"checker"}}
```

**Speckled Stone:**
```json
{"type":"noise","params":{"frequency":0.25,"octaves":3,"seed":12345}}
```

**Smooth Layers:**
```json
{"type":"gradient_noise","params":{"frequency":0.05,"octaves":2,"seed":67890}}
```

**Weighted Random:**
```json
{"type":"random","params":{}}
// Use palette stack sizes for weights!
```

---

## Troubleshooting

❌ Pattern not loading → Check JSON syntax at jsonlint.com  
❌ "Pattern not found" → Fix load order (filename prefix)  
❌ Too smooth → Increase frequency or octaves  
❌ Too speckled → Decrease frequency or octaves  
❌ Wrong blocks → Check palette slot order (top-left = 0)  

---

**See CUSTOM_PATTERN_GUIDE.md for full documentation**
