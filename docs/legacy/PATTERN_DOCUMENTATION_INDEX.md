# Documentation Overview

This folder contains comprehensive documentation for Better Builder's Wands custom patterns.

## Available Documentation

### 📘 CUSTOM_PATTERN_GUIDE.md
**The complete guide - read this for everything you need to know!**

Contains:
- Introduction and getting started
- Complete JSON schema structure
- All 6 pattern types with detailed explanations
- 8+ complete working examples
- Advanced techniques (multi-layer composites, weighted randomization, pattern families)
- Troubleshooting section
- Quick reference tables
- Pattern ideas collection

**Size:** ~1000 lines | **Difficulty:** All levels | **Time to read:** 30-45 minutes

---

### 📄 PATTERN_QUICK_REFERENCE.md
**Quick lookup - keep this open while creating patterns!**

Contains:
- Basic template
- All pattern types with parameter syntax
- Common value guidelines
- Quick recipes
- Troubleshooting checklist

**Size:** ~150 lines | **Difficulty:** Reference | **Time to read:** 5 minutes

---

### 📋 IMPLEMENTATION_SUMMARY.md
**Technical implementation details for developers**

Contains:
- Implementation overview of CLIENT_AUTHORITATIVE_PATTERN_SPEC v2.0.0
- Files created and modified
- Security model
- Performance optimizations
- Build verification

**Size:** ~280 lines | **Difficulty:** Advanced/Developer | **Time to read:** 15 minutes

---

### 📁 config/betterbuilderswands/patterns/
**Example pattern files you can use and modify!**

Contains:
- 5 ready-to-use example patterns
- README with usage instructions
- Templates you can copy and customize

---

## Getting Started Guide

### For Players

1. **Read:** Start with `CUSTOM_PATTERN_GUIDE.md` sections:
   - Introduction
   - Getting Started
   - Schema Structure
   - Pick ONE pattern type to learn first (recommend: `grid`)

2. **Try:** Use the example patterns in `config/betterbuilderswands/patterns/`
   - Load up a creative world
   - Get a pattern wand
   - Fill the palette with blocks
   - Try the example patterns

3. **Create:** Copy an example file and modify it
   - Start simple (change tile sizes or seeds)
   - Validate JSON syntax
   - Restart Minecraft
   - Test your pattern!

4. **Reference:** Keep `PATTERN_QUICK_REFERENCE.md` open while building

---

### For Advanced Users

1. **Master the basics:** All 6 pattern types
2. **Learn advanced techniques:**
   - Multi-layer composites
   - Pattern families
   - Weighted randomization
3. **Create pattern packs:** Collections of themed patterns
4. **Share:** Post your patterns for others to use!

---

### For Developers

1. **Read:** `IMPLEMENTATION_SUMMARY.md` for technical details
2. **Review:** Source code in `src/main/java/portablejim/bbw/core/pattern/PatternRegistry.java`
3. **Extend:** Add new pattern types by:
   - Creating new `IPlacementPattern` implementation
   - Adding to `PatternRegistry.createPattern()`
   - Updating this documentation

---

## Feature Summary

### What You Can Do

✅ Create unlimited custom patterns  
✅ 6 different pattern types (grid, noise, gradient_noise, random, scaled, composite)  
✅ Client-side only (no server modifications needed)  
✅ JSON-based (easy to edit and share)  
✅ Hot-reload support (with keybind)  
✅ Pattern parameters (frequency, octaves, tile sizes, etc.)  
✅ Pattern dependencies (scaled, composite)  
✅ Weighted randomization (via palette stack sizes)  

### Pattern Capabilities

| Pattern Type | Repeating | Organic | Smooth | Scalable | Layerable |
|--------------|-----------|---------|--------|----------|-----------|
| Grid | ✅ | ❌ | ❌ | ✅ | ✅ |
| Noise | ❌ | ✅ | ❌ | ✅ | ✅ |
| Gradient Noise | ❌ | ✅ | ✅ | ✅ | ✅ |
| Random | ❌ | ✅ | ❌ | ✅ | ✅ |
| Scaled | (inherited) | (inherited) | (inherited) | ⭐ | ✅ |
| Composite | (blended) | (blended) | (blended) | ✅ | ⭐ |

---

## Common Questions

**Q: Do I need to modify server files?**  
A: No! Patterns are client-side only. The server validates placements but never sees your pattern definitions.

**Q: Can I share my patterns?**  
A: Yes! Just copy the JSON file to someone else's patterns folder.

**Q: How many patterns can I have?**  
A: Unlimited! Performance depends on pattern complexity, not count.

**Q: Can I use modded blocks?**  
A: Yes! Patterns work with any blocks in your palette, including modded blocks.

**Q: What if I break the JSON?**  
A: The pattern won't load. Check console for errors and validate at jsonlint.com.

**Q: Can patterns place air/gaps?**  
A: Yes! Empty palette slots create gaps in the pattern.

---

## Support

- **Documentation Issues:** File an issue on GitHub
- **Pattern Help:** Check troubleshooting section in CUSTOM_PATTERN_GUIDE.md
- **Share Patterns:** Post on mod forums or Discord

---

## Version Info

- **Pattern System Version:** 2.0.0
- **Schema Version:** 1
- **Documentation Date:** 2026-08-05
- **Mod Version:** GTNH fork for Minecraft 1.7.10

---

**Ready to get started? Open CUSTOM_PATTERN_GUIDE.md and begin your pattern journey!** 🎨
