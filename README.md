# Mango Glass

Reusable Android rendering and interaction library. Reusable Android preview. The versioned local Maven bundle and standalone sample are documented in [Delivery](docs/engine-implementation/DELIVERY.md). No application, IME, signing, network permission or auto-publishing. [Engine roadmap](ENGINE.md) · [Motion Lab](motion-lab/README.md) · [Planning assignment](motion-lab/glass/PLANNER.md) · [Agent handoff](PROMPT.md)

## Consume in another Android project

Pin a reviewed revision of Batmancpu/expmango as a Git submodule at vendor/mangoglass. In the host settings.gradle.kts add

```kotlin
include(":mangoGlass")
project(":mangoGlass").projectDir = file("vendor/mangoglass/glass")
```

Provide compatible Android library and Kotlin Android plugins in the host root (see this repo's build.gradle.kts). Add implementation(project(":mangoGlass")) in the app dependencies. Initialize submodules in CI. Alternatively use a verified glass-release.aar and Kotlin runtime in your host. Preserve LICENSE. No published Maven coordinate yet.

## Draw in a View

Import io.github.batmancpu.mangoglass.* and android.graphics.*. Keep one GlassLens per control. Example inside onDraw with an app-owned, canvas-aligned BitmapShader called background and a RectF called cell.

```kotlin
val pose = pressPose(cell.height()/2f, dx, dy, isPressed)
val refracting = lens.draw(canvas, cell, cell.height()/2f, background,
    pose, fingerX, fingerY, if (isPressed) 1f else 0f)
```

This minimal example uses the direct target for a round button. For elastic settling retain a Spring per translation and scale channel and step with elapsed seconds until at rest. Do not rotate elongated fields with the drag. Draw glyphs separately, keep touch bounds fixed, handle cancel and invalidate while changing. The host owns touch, accessibility, content capture, shader mapping and lifecycle. Never capture the control inside its own source. Release the lens with its source when leaving the screen. A static bitmap demonstrates optics only. A null source or opaque mode selects a solid fill. Hardware RuntimeShader requires API 33+. Verify the returned mode and actual pixels.

Run Gradle 8.11.1 with JDK 17 and Android SDK 35 using `gradle :glass:testDebugUnitTest :glass:assembleRelease :glass:lintDebug`. Motion Lab is development tooling only. Its MIT upstream notices remain with each source.

The former keyboard project is preserved in [Git history](https://github.com/Batmancpu/expmango/tree/fa39ebc7ecf3ce0d7168b3d7ae9d4fc4689979fa). Do not install historical APKs as this library.

## Lab

The separate `demo` application uses synthetic pixels and no network or media permissions.
Build with `gradle :demo:assembleDebug`. The Verify Mango Glass workflow uploads
`mango-glass-lab-debug` as an Actions artifact. Its debug signer may differ between
runs, so an in-place lab upgrade is not guaranteed. The production Player key is
never used. Source and Mode select fallback independently. Clock pauses the grid.
Use the source-off path as the negative control. Device rendering and screenshot
inspection remain required for optical acceptance.

The optional `:glass-compose` module binds the scene controller to Compose.
Register host-owned sources with `SourceRegistry` and provide a `SourceProvider`
whose `ShaderSampleLease` maps window coordinates to the source. Controls must
remain outside that source. `Modifier.glassPress` draws behind host content and
provides press feedback. The host owns click semantics and actions. Keep a stable
control ID and source generation. Null or rejected leases select the solid path.
