# TASK-01: Project Setup & Dependencies

## Status
- [ ] Not Started
- [ ] In Progress
- [x] Complete
- [ ] Blocked

## Assignment
**Assigned To:** Kiro AI Agent
**Estimated Effort:** 4 hours
**Actual Effort:** ~30 minutes (automated)

---

## Required Reading

**📚 Before starting this task, read:**

1. **MUST READ:**
   - `docs/implementation/01_OVERVIEW.md` (sections: Project Structure, Dependencies)
     - Understand package layout
     - Know why LuaJ was chosen
     - See dependency configuration

2. **RECOMMENDED:**
   - `SCRIPTED_PATTERN_SPEC.md` (section: 1.1 Technical Viability)
     - Context on LuaJ decision
   - `docs/implementation/00_IMPLEMENTATION_ROADMAP.md` (section: Dependencies)
     - See full dependency tree

**Estimated Reading Time:** 15 minutes

---

## Dependencies

### Input
- Existing Better Builder's Wands codebase
- build.gradle file
- Access to Maven Central

### Output
- LuaJ dependency added and working
- Package structure created
- Basic project configuration
- Gradle build succeeds

### Depends On
- None (can start immediately)

---

## Description

Set up the project infrastructure for the scripted pattern system. This includes adding the LuaJ dependency, creating the package structure, and verifying the build system works correctly.

This is a foundational task that other tasks depend on.

---

## Requirements

### Functional Requirements
1. Add LuaJ 3.0.1 dependency to project
2. Create package structure for new code
3. Verify dependency resolves correctly
4. Ensure build completes successfully
5. No conflicts with existing dependencies

### Non-Functional Requirements
- LuaJ should not conflict with other mods
- Minimal size increase (~300KB)
- Compatible with Minecraft 1.7.10 / Java 8

---

## Implementation Details

### 1. Add LuaJ Dependency

Edit `build.gradle`:

```groovy
dependencies {
    // Existing dependencies...
    
    // Lua scripting engine
    compile 'org.luaj:luaj-jse:3.0.1'
}
```

### 2. Create Package Structure

Create these directories:

```
src/main/java/portablejim/bbw/
├── patterns/
│   ├── scripted/           (NEW)
│   │   ├── ScriptedPattern.java
│   │   ├── ScriptEngine.java
│   │   ├── ScriptSandbox.java
│   │   ├── CompiledScript.java
│   │   ├── ScriptException.java
│   │   ├── PatternScriptLoader.java
│   │   ├── ScriptCache.java
│   │   └── api/            (NEW)
│   │       ├── NoiseAPI.java
│   │       ├── PaletteAPI.java
│   │       └── UtilAPI.java
│   └── (existing pattern code)
└── utils/
    └── noise/              (NEW)
        ├── PerlinNoise.java
        ├── SimplexNoise.java
        └── VoronoiNoise.java

src/test/java/portablejim/bbw/
├── patterns/
│   └── scripted/           (NEW)
│       ├── ScriptEngineTest.java
│       ├── SandboxSecurityTest.java
│       └── (other test files)
└── utils/
    └── noise/              (NEW)
        └── NoiseTest.java
```

### 3. Create Resource Directories

```
src/main/resources/patterns/
└── examples/               (NEW)
    ├── README.txt
    ├── checkerboard.lua
    ├── natural_stone.lua
    ├── ripples.lua
    └── bricks.lua
```

### 4. Verify Build

```bash
./gradlew clean build
```

Should complete without errors.

---

## Acceptance Criteria

- [x] LuaJ dependency added to build.gradle
- [x] Gradle resolves LuaJ 3.0.1 successfully
- [x] All package directories created
- [x] Test directory structure created
- [x] Resource directory structure created
- [x] `./gradlew build` succeeds
- [x] No dependency conflicts reported
- [x] Git commit with setup changes

---

## Testing Requirements

### Verification Steps

1. **Dependency Resolution:**
   ```bash
   ./gradlew dependencies
   ```
   Should show `org.luaj:luaj-jse:3.0.1` in compile classpath

2. **Build Success:**
   ```bash
   ./gradlew clean build
   ```
   Should complete with `BUILD SUCCESSFUL`

3. **LuaJ Availability:**
   Create test file `src/test/java/portablejim/bbw/LuaJTest.java`:
   ```java
   import org.luaj.vm2.Globals;
   import org.luaj.vm2.lib.jse.JsePlatform;
   import org.junit.Test;
   import static org.junit.Assert.*;
   
   public class LuaJTest {
       @Test
       public void testLuaJAvailable() {
           Globals globals = JsePlatform.standardGlobals();
           assertNotNull(globals);
       }
   }
   ```
   
   Run: `./gradlew test --tests LuaJTest`

4. **Package Structure:**
   Verify all directories exist:
   ```bash
   # Windows
   dir src\main\java\portablejim\bbw\patterns\scripted
   dir src\main\java\portablejim\bbw\utils\noise
   
   # Linux/Mac
   ls src/main/java/portablejim/bbw/patterns/scripted
   ls src/main/java/portablejim/bbw/utils/noise
   ```

---

## Notes

### Dependency Information
- **LuaJ Version:** 3.0.1
- **License:** MIT (compatible with mod)
- **Size:** ~300KB
- **Java Version:** Compatible with Java 8+
- **Maven Coordinates:** `org.luaj:luaj-jse:3.0.1`

### Alternative Approaches Considered
- **Nashorn (JavaScript):** Rejected due to slower performance and deprecation
- **GraalVM JS:** Rejected due to large dependency size
- **Custom DSL:** Rejected due to development time

### Potential Issues
- **Mod Conflicts:** ComputerCraft also uses LuaJ, but should coexist fine
- **Shading:** If conflicts arise, can use Gradle shadow plugin
- **Version:** LuaJ 3.0.1 is stable, don't upgrade without testing

### References
- Implementation docs: `docs/implementation/01_OVERVIEW.md`
- LuaJ documentation: http://www.luaj.org/luaj/3.0/README.html

---

## Change Log

| Date | Change | Author |
|------|--------|--------|
| 2026-08-06 | Initial task creation | - |

---

**Last Modified:** 2026-08-06
**Priority:** HIGH (blocks TASK-06, TASK-07)
