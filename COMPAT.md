# Minecraft version compatibility layer

Meteor Client is compiled against a single Minecraft version at a time. This document describes
the compatibility layer and the multi-version build that keep version-specific knowledge in one
place, so supporting another Minecraft version is a bounded change instead of a full-repo update.

## Goal

- The common code in `src/main/java` is version-agnostic and programs against `ICompat`.
- Version-specific code lives in `src/mc/<version>/` and is the only thing that changes per version.
- Each supported version is described by `gradle/mc-versions/<version>.properties`.
- The build produces one jar per version; the compatibility layer implementation is selected at
  runtime, so the common code has no compile-time dependency on a particular version.

## Layout

```
src/main/java/meteordevelopment/meteorclient/compat/
    ICompat.java          version-agnostic contract (no net.minecraft imports)
    Compat.java           resolves and holds the active implementation
    McVersion.java        comparable representation of a Minecraft version
    ScreenKind.java       version-agnostic classification of the open screen
src/main/java/meteordevelopment/meteorclient/mc/            (shared, version-agnostic)
    McTexture.java        opaque handle to a texture of a version-specific type
src/mc/<version>/meteordevelopment/meteorclient/mc/
    Vanilla.java          the version specific shims the shared code calls
    MixinTargets.java     the mixin target names that differ per version
src/main/resources/meteor-compat.properties   template; the impl class is substituted at build time
src/mc/26.2/              sources compiled only for Minecraft 26.2 (incl. compat/impl/Mc262Compat)
src/mc/26.3/              sources compiled only for Minecraft 26.3 (incl. compat/impl/Mc263Compat)
src/mc/26.4/              sources compiled only for Minecraft 26.4 (incl. compat/impl/Mc264Compat)
                           a version tree is a java source root only; version specific
                           resources live in src/mc/<version>/resources
gradle/mc-versions/       one <version>.properties per supported version,
                          plus an optional <version>.classtweaker access widener
scripts/build-all-versions.sh                builds every registered version
scripts/detect-moved-classes.py              reports which classes moved between two versions
```

`ICompat` must never reference a `net.minecraft.*` type: every method returns primitives, strings,
enums, or version-agnostic types (`McVersion`, `ScreenKind`) plus JOML's `Matrix4f`, which is a
plain library type. The `checkCompatLayer` Gradle task enforces this across all source roots.

## Building a specific version

```
./gradlew build                          # default version (from libs.versions.toml)
./gradlew build -PminecraftVersion=26.3  # explicit version
./scripts/build-all-versions.sh          # one jar per registered version
```

Currently registered: **1.14** through **26.4**. Every stable Minecraft release distributed by
Fabric in that span has a descriptor in `gradle/mc-versions/`. The build, the CI workflow and
`scripts/build-all-versions.sh` discover the versions from that directory, so adding a version
there is all it takes to support it — see *Adding a new Minecraft version* below.

Selecting an unknown version fails fast with the list of registered versions.

### What a version descriptor controls

`gradle/mc-versions/<version>.properties` drives everything that differs per version:

| Key | Purpose |
| --- | --- |
| `minecraft`, `fabric-api` | Minecraft and Fabric API coordinates |
| `fabric-api-modules` | Fabric API module layout: absent = current modules, empty = monolithic jar (pre-1.19.2), comma separated list = the modules to include (`fabric-resource-loader-v0` before 1.21.9) |
| `compat-impl` | FQCN of the `ICompat` implementation substituted into `meteor-compat.properties` |
| `exclude-sources` | shared/version-tree sources to omit on this release; matching mixin entries are stripped too |
| `legacy-source` | upstream commit whose `src/main/java`, `src/main/resources` and `gradle.properties` are extracted into `build/legacy-sources/<version>` and compiled instead of the shared tree |
| `legacy-mappings` | optional Yarn mapping override for a legacy snapshot (otherwise taken from the commit's `gradle.properties`) |

Alongside the descriptor, `gradle/mc-versions/<version>.classtweaker` is used as the access widener
if it exists, otherwise the shared `src/main/resources/meteor-client.classtweaker`. Wideners drift
too: 26.3 moved the GPU backend classes and made `RenderPipeline.Builder` non-extensible, so the
shared file cannot validate against it.

## Cross-version shims

Most of the code does not need a Minecraft type at all, so it lives in `src/main/java` and is
compiled for every supported version. The few places where a Minecraft type differs between
versions are bridged by two small per-version classes in `src/mc/<version>/.../mc/`:

* **`Vanilla`** — static helpers with the same signature and behaviour in every version, for
  everything that changed shape: `swing(player, hand)`, `copy(blockPos)`, `openUri(url)`,
  `isFuel(item)`, `chat(...)`, `signUpdate(...)`, `mapImage(...)`, `createTexture(...)` and so on.
  The shared code calls `Vanilla.foo(...)` and does not know which Minecraft version it runs on.
* **`MixinTargets`** — the mixin target names that differ. Mixin annotation values have to be
  compile time constants, so the shared mixins refer to `MixinTargets.FOIL_SUBMIT_METHOD` and the
  version specific class holds the actual name.

Both classes are version specific on purpose: they are the only place that knows how 26.2, 26.3
and 26.4 differ. Adding a version means writing those two files, not forking the modules.

What is left in `src/mc/<version>/` is the code that genuinely has to name a Minecraft type:

* the custom renderer, built on `RenderPipeline` and the GPU types (17 files),
* the mixins whose *handler signature* follows a changed method — Mixin requires the callback to
  take exactly the same arguments as the target, so those cannot be shared,
* the mixins that need the target class as a class literal rather than a string,
* the compatibility implementation itself.

Everything else — 918 of the 962 files — is compiled once and shared by all versions.

### String-based type lists

Minecraft constants such as `EntityType.WARDEN`, `Items.MACE` or `Blocks.OXIDIZED_COPPER` exist only
in some versions. Instead of hardcoding them, shared code uses namespaced identifier strings from
`meteordevelopment.meteorclient.mc.TypeIds` (attackable/rideable entities, weapons, shulker boxes,
storage blocks) and resolves them at runtime through `Vanilla.typeId(...)` and
`meteordevelopment.meteorclient.utils.entity.TypeMatch`. A type that does not exist in the running
version simply never matches.

The remaining direct constant references go through reflection-based facades in
`src/mc/<version>/.../mc/`:

* `EntityTypes`, `BlockEntityTypes` — entity/block entity type constants;
* `Items`, `Blocks` — item and block constants;
* `Vanilla.item(id)`, `Vanilla.resolveItems(ids)` — resolve items by identifier;
* `Vanilla.isMace(stack)`, `Vanilla.maceDamageBonus(...)` — the mace exists only in newer versions,
  so it is disabled everywhere else instead of being special-cased in every module.

Each facade resolves the field at runtime and returns `null` when it is absent in that version.
Shared code keeps its familiar `EntityTypes.PLAYER` / `Items.DIAMOND_SWORD` syntax, while the
version-specific `src/mc/<version>/` layer owns the lookup.

### Older versions

`src/mc/1.14.4` through `src/mc/1.21.11` use a reflection-based `ICompat` implementation: every
concept is discovered by name at runtime, so the same code works across the 1.x API changes without
referencing 26.x-only classes such as `ProjectionMatrixBuffer` or `ResourceLoadStateTracker`.

Some Minecraft types were simply **renamed** between 1.x and 26.x. Shared code uses the 26.x name,
and each older version tree provides a shim in the original Minecraft package so no shared source
has to change:

* `net.minecraft.resources.Identifier` — extends `ResourceLocation` (renamed in 26.x);
* `net.minecraft.IdentifierException` — extends `ResourceLocationException`;
* `net.minecraft.core.registries.BuiltInRegistries` — resolves the old `Registry` static fields
  reflectively (this class moved out of `Registry` in 1.19.3).

For 1.21+ `ResourceLocation` became `final` with private constructors, so
`gradle/mc-versions/1.21*.classtweaker` widens it (`extendable`) and makes its constructors
`accessible`. Those files are copies of the shared widener with entries for absent classes removed.

Older version trees ship a legacy OpenGL renderer that implements the 26.x render API surface
(`MeshBuilder`, `MeshRenderer`, `Renderer2D/3D`, GPU type shims, and a `GuiGraphicsExtractor`
stand-in) on top of the classic `GL`/`Shader`/`Mesh` code. Sources that still name a Minecraft
class absent in a given version are listed in that descriptor's `exclude-sources` property;
`compileJava` omits them and `processResources` removes the corresponding entries from
`meteor-client.mixins.json`. This keeps the shared code unchanged while dropping only the
version-specific features that cannot work on that release.

Releases before 1.21.5 instead use a **historical source snapshot**: `legacy-source` names the
upstream commit whose sources and original Yarn mappings are extracted automatically. The
extraction rewrites the Starscript package to `org.meteordev.starscript`, removes integrations
whose optional libraries are not shipped, patches a handful of epoch-specific API calls, and
adds compile-only stubs from `scripts/legacy-stubs/` for Baritone, the old Fabric keybinding API
and similar compile-time-only dependencies. Those stubs are never bundled into the jar; they
only keep the original modules compilable. After changing the extraction rules, delete
`build/legacy-sources/*` to force a fresh snapshot.

Minecraft 1.14–1.14.3 reuse the 1.14.4 snapshot, with version-specific overrides in
`src/mc/1.14/`–`src/mc/1.14.3/` for the few 1.14.4-only calls (`PlayerActionResponseS2CPacket`,
`BlockPos.Mutable.setX/setY/setZ`, `ClientPlayNetworkHandler.getConnection()` and collision
queries). Their descriptors set `version-sources=true`, so the extraction drops the matching
snapshot files and compiles the `src/mc` copies instead. They also pin
`legacy-mappings=1.14.4+build.18` because the newer TinyRemapper in Loom 1.20 rejects duplicate
class names in the native 1.14.x Yarn mappings, while the 1.14.4 mappings remap those jars cleanly.

## How the implementation is selected

`Compat.init()` resolves the implementation class name in this order:

1. the `meteor.compat.impl` system property (handy for tests),
2. the `impl` key of `/meteor-compat.properties` (substituted at build time from the version
   descriptor's `compat-impl`),
3. `meteordevelopment.meteorclient.compat.impl.Mc262Compat` (the default).

`Compat.init()` is called from `MeteorClient.onInitializeClient()` right after the global `mc`
accessor is set, before any `@PreInit` code runs. `Compat.get()` also lazily initializes the layer.

## What is behind the adapter now

These are the operations that changed most often across Minecraft versions:

| Concern | API | Why it is version-fragile |
| --- | --- | --- |
| Version identity | `versionName()`, `version()` | `SharedConstants` / world-version API |
| Window metrics | `getWindowWidth/Height()`, `getGuiScale()` | `Window` accessors |
| Session | `getWorldName()`, `getWorldTime()` | `Minecraft.getCurrentServer`, storage source, `level` |
| Render distance | `getRenderDistance()` | options + private packet-listener field |
| Resource reload | `isLoading()` | private reload-state tracker |
| In-game state | `isInGame()` | `level` / `player` fields |
| HUD visibility | `isHudHidden()`, `setHudHidden()` | deep `GameRenderer` render-state internals |
| Projection | `applyProjection(boolean)` | `Projection`, `ProjectionMatrixBuffer`, `RenderSystem` |
| Screens | `currentScreenKind()`, `closeCurrentScreen()` | `Minecraft.gui` / screen classes get renamed |

Call sites already migrated: `MeteorClient`, `Utils`, `MeteorStarscript`.

## Adding a new Minecraft version

1. Create `gradle/mc-versions/<version>.properties` with the Minecraft version, the matching
   Fabric API version, the compile-only mod versions and `compat-impl`. If the vanilla classpath
   no longer provides a dependency the shared code needs, list it in `extra-compile-deps`.
2. Copy `src/mc/<current>/` to `src/mc/<version>/` and rename the compatibility implementation
   (`Mc262Compat` -> `Mc26xCompat`).
3. Run `scripts/detect-moved-classes.py src/mc/<current> <current> <version>` to get the exact list
   of classes that moved, then rewrite the imports.
4. Compile: `./gradlew build -PminecraftVersion=<version>` and fix what is left by hand.
5. If the access widener no longer validates, add `gradle/mc-versions/<version>.classtweaker`.
6. Fill in `src/mc/<version>/.../mc/Vanilla.java` and `MixinTargets.java` with the new names, and
   move the code that no longer needs a Minecraft type back into `src/main/java`.
7. Audit the mixins (see *Auditing the mixins*): a stale target compiles but crashes the game.

## Third party dependencies

The mod ships with **no third party dependencies**. What is left in the build is:

| Dependency | Kind | Why |
| --- | --- | --- |
| Minecraft, Fabric Loader, Fabric API | platform | the mod runs on it |
| `fabric-renderer-indigo` | compile only, part of Fabric API | the indigo renderer mixin |
| `meteordevelopment:orbit` | bundled (jar-in-jar) | Meteor's own event bus |
| `org.meteordev:starscript` | bundled (jar-in-jar) | the scripting API for addons |
| `net.raphimc:MinecraftAuth` | bundled (jar-in-jar) | the Microsoft account login |

Everything else was removed: the Sodium / Lithium / Iris / ModMenu / ViaFabricPlus / Baritone
integrations, LWJGL's `tinyfd` (files are picked with the in-game `FileBrowserScreen` instead),
`reflections` (addons use `AddonManager#onInitialize` instead of the reflective init) and the Netty
SOCKS proxy handlers (the proxy system is gone).

## Worked example: porting 26.2 to 26.3, and 26.3 to 26.4

Both ports **compile and produce a jar** (`./gradlew build -PminecraftVersion=26.3` /
`=26.4`). See `src/mc/26.3/README.md` and `src/mc/26.4/README.md` for the full status and the
list of runtime risks that still need in-game verification.

### 26.2 -> 26.3

| Stage | Errors |
| --- | --- |
| 26.2 sources compiled against 26.3, untouched | 542 |
| after mechanically rewriting the 27 moved GPU packages | 221 |
| after relocating the 64 affected files into per-version directories | 181 |
| after the render-submission / packet / input rework | 31 |
| after the render-pipeline, GL-mixin and `ItemInHandRenderer` rework | 21 |
| after the authlib 10 port | 9 |
| after the per-version access widener | **0** |

### 26.3 -> 26.4

| Stage | Errors |
| --- | --- |
| 26.3 sources compiled against 26.4, untouched | 100 |
| after the package moves (`RenderPipeline`, `VertexFormat`, `DownloadQueue`) | 24 |
| after the texture rework and the per-version relocations | 1 |
| after the access widener and the `SaveMapCommand` rework | **0** |

26.4 is interesting because Mojang reverted the GPU API experiment of 26.3: the pipeline and
vertex classes are back under `com.mojang.blaze3d.*`, while the rest of `com.mojang.renderpearl.*`
(the backend, the device and texture API) stayed. The texturing stack was reworked on top of that
(`AbstractTexture` -> `TextureHandle`, `DynamicTexture` -> `TextureResources.from2dImage`).

Selected changes, all verified against the 26.3 jar/bytecode before applying:

* All `com.mojang.blaze3d.*` -> `com.mojang.renderpearl.*` import rewrites (27 classes).
* `LivingEntity.swing(hand)` -> `swing(hand, SwingAnimation.DEFAULT, false)`. Disassembling
  26.3's `swing()` shows it only broadcasts `ClientboundSwingAnimationPacket` from a
  `ServerLevel`, so the client no longer sends a swing packet at all.
* `new BlockPos(blockPos)` -> `blockPos.immutable()`; the copy constructor was removed.
* `InputConstants.isKeyDown(window, key)` -> `isKeyDown(key)`.
* `EnderMan` -> `Enderman`.
* **authlib 9 -> 10**: `com.mojang.authlib.yggdrasil.*` -> `com.mojang.authlib.services.*` and
  `YggdrasilAuthenticationService` -> `MinecraftServicesDiscoveryService`.

That is the honest cost of a Minecraft update: the compatibility layer removes the *structural*
churn, but Mojang still changes gameplay and networking APIs that Meteor's ~200 modules use
directly, and those ported call sites change behaviour that cannot be validated by compiling
alone.

### Reading the game

A mixin that targets a method which no longer exists compiles fine and then **throws when the
game starts**, so compiling is not enough. Before a mixin is written or moved, its target is
read from the jar of the game it has to run in — the very class files the game loads:

```bash
cd /tmp && unzip -o ~/.minecraft/versions/"Fabric 26.3"/"Fabric 26.3.jar" \
    'net/minecraft/client/gui/GuiGraphicsExtractor.class'
javap -c -l -p net/minecraft/client/gui/GuiGraphicsExtractor.class
```

The output holds the bytecode of every overload with its line numbers and its local variable
table, and answers everything a mixin depends on: which overload really contains the call an
`@At` points at, the order of the parameters a handler has to take, and the names of the locals
an `@Local` capture needs. For a version that is not installed the class comes from the loom
cache instead
(`~/.gradle/caches/fabric-loom/minecraftMaven/net/minecraft/minecraft-merged-deobf/<version>/`).

A mixin that names the descriptor of its target has to name the one of the version it is built
for, so the descriptors that differ live in `MixinTargets` like the names of the methods do.

### Two things the build had to learn

The port also surfaced version differences that a shared build cannot assume. Both are now
modelled per version rather than by hand:

* **Access wideners are version-specific.** `src/main/resources/meteor-client.classtweaker` cannot
  validate against 26.3 (the GPU backend classes moved and `RenderPipeline.Builder` became
  non-extensible). The build prefers `gradle/mc-versions/<version>.classtweaker` and falls back to
  the shared one. Older Fabric API releases ship class tweakers in the `intermediary` namespace;
  for those versions the build disables Loom's transitive access widener processing so Minecraft
  setup does not fail on dependency jars.
* **The vanilla classpath is not a fixed dependency set.** 26.3 dropped LWJGL's `tinyfd`, which
  Meteor used for file dialogs. Rather than pulling the library back in, the mod now picks files
  with its own in-game `FileBrowserScreen`.
* **`exclude-sources` applies to both source roots.** Entries are relative to `src/main/java`
  or `src/mc/<version>/`; this is how features that rely on APIs introduced in 26.x are disabled
  on older versions. Use `-PjavacMaxErrs=N` when auditing a version with many API gaps.
* **Loom needs a different mode for 1.x and 26.x.** 26.x jars are already deobfuscated, so
  `settings.gradle.kts` enables `fabric.loom.disableObfuscation` before the remap plugin is applied.
  Obfuscated 1.x jars keep remapping enabled and get explicit Mojang mappings; their Minecraft
  manifests also omit libraries that 26.x bundles, so slf4j, Mixin, MixinExtras, JSpecify and JOML
  are added as compile-only dependencies for those versions.
* **Loom must understand Mojang's suffixed LWJGL versions.** The 26.4 manifest declares
  `org.lwjgl:lwjgl:3.4.3-mojang`; Loom 1.17 parsed `3-mojang` as an integer and failed during
  Minecraft setup. The build pins Loom 1.20.1 and Gradle 9.9.4 (the minimum Loom 1.20 accepts).


## Migrating existing code

Replace direct Minecraft access with `Compat.get().<method>()`:

```java
// before
public static int getWindowWidth() {
    return mc.getWindow().getWidth();
}

// after
public static int getWindowWidth() {
    return Compat.get().getWindowWidth();
}
```

For `instanceof` checks against Minecraft classes, classify instead:

```java
// before
if (mc.gui.screen() instanceof TitleScreen || mc.gui.screen() instanceof JoinMultiplayerScreen) ...

// after
if (Compat.get().currentScreenKind() == ScreenKind.TITLE) ...
```

## Gotchas

- **Wrapper types.** An operation that must return a Minecraft object needs a version-agnostic
  wrapper (or a classification like `ScreenKind`) before it can cross the adapter boundary.
- **Types Meteor extends.** Meteor's own classes extend Minecraft types (`WidgetScreen extends
  Screen`, `Setting`, ...). Those types necessarily stay in Meteor's signatures.
- **Gameplay and networking APIs are not stable.** Items, packets and entity methods change between
  versions, so those call sites must move either into `src/mc/<version>/` or behind new adapter
  methods.
- **Mixins stay version-specific.** Mixins and accessors target internal signatures by design.

## Verification

Always prefix Gradle invocations with `timeout`, for example:

```
timeout 420 ./gradlew compileJava -PminecraftVersion=26.4 -PjavacMaxErrs=2000 --no-daemon --no-parallel -Dorg.gradle.jvmargs="-Xmx6G"
```

```
./gradlew compileJava         # compiles the mod against the configured Minecraft version
./gradlew checkCompatLayer    # asserts the compatibility API stays version-agnostic
./scripts/build-all-versions.sh   # one jar per registered version
```

### Current verification status

- The full `build` task is green for every registered descriptor: `1.14`–`1.21.11` and
  `26.1`–`26.4`. Run `scripts/build-all-versions.sh` to reproduce the sweep.
- `checkCompatLayer` passes across all registered source roots.
- Mixin target audit passes for `26.4` (re-run `scripts/audit-mixin-targets.py 26.4` after
  descriptor/target changes).
- `processResources` converts checked-in `classTweaker`/access-widener files to the named
  namespace for 1.x builds so `remapJar` can remap them; 26.x keeps the original official file.
- Runtime behaviour in a running game has not been verified for every version.

Compiling is necessary but not sufficient: a mixin whose target method no longer exists still
compiles and then throws while the game starts — reading the target from the game jar (see
above) covers that class of failure. What neither covers is behaviour, which needs a running
game.
