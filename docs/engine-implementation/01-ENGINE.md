# Shared implementation contracts

All names below are proposed. Version units and public semantics first. Do not expose a consumer's navigation enums, Compose internals, Media3 classes or GPU handles through the math API.

## Module boundary

| Module | Minimum responsibility | Forbidden dependency |
|---|---|---|
| :glass | Preserve existing GlassLens, Spring, Pose and pressPose signatures, add pure geometry, controller, policies and Android Canvas backend. Pure math must run in local JVM tests. | Compose, app, video |
| :glass-compose | Source host, stable state, effects, gestures, semantics and component shells. Optional Backdrop binding isolated behind SourceProvider. | consumer data, Activity singleton |
| :glass-video-contract | Versioned portable pose packet, sampling transform, role coefficients and synthetic conformance vectors. May start as a small package in :glass. | decoder, DRM, GL surface creation |
| :demo | Independent interactive lab and offline fixture runner using public APIs only. | published runtime dependency, production key |
| motion-lab | Host-only timeline, comparison, calibration, artifact validation. | APK packaging |

Public shapes in Kotlin pseudocode. Define binary compatibility fixtures for Kotlin defaults, named parameters and Java access. New overloads instead of breaking the preview.

~~~kotlin
data class FrameKey(val scene: Long, val tick: Long, val timeNs: Long)
data class SourceKey(val id: Long, val generation: Long)
enum class Material { Regular, Clear, Diffuse, Edge, Solid, None }
enum class Mode { Refractive, Diffused, Tinted, Opaque, DirectVideo }
interface GlassController {
    fun input(event: GlassInput)
    fun advance(key: FrameKey, geometry: LayoutSnapshot): ScenePose
    fun cancel(reason: CancelReason)
}
interface SourceProvider {
    fun acquire(key: SourceKey, regionPx: Region, frame: FrameKey): SampleLease?
    fun invalidate(key: SourceKey)
}
interface VideoPoseSink {
    fun submit(packet: PosePacket)
    fun clear(generation: Long)
}
~~~

- LayoutSnapshot stores stable IDs, window-pixel rects before visual deformation, anchor union, path, density, layout direction, safe area, IME, local→window and window→source matrices and clip bounds. Matrix convention column vectors, post-projection divide when necessary. Reject singular matrices. Time monotonic ns, velocity px/s, angles radians internally. Convert preview Pose degrees only at boundary. No nonfinite values. Limits are dp converted once per layout generation.
- GlassInput includes Down, Move, Up, Cancel, Focus, Activate, ChangeValue, ScrollConsumed, Fling, Retarget, HostPaused. ScenePose carries one frame key and immutable node poses with geometry, opacity, velocity, light, glyph offset, coverage, shadow bounds, selected progress, role and mode. Command intents are separate deduplicated events. The host owns selection, navigation, seek, value, text, focus, modal stack and persistence. Successful host feedback confirms committed state.
- SourceProvider returns an owner-thread lease with acquisition frame, mapping, valid extent, colour space and sampling capability. Release within the draw transaction. Never recycle an in-flight texture. Do not expose a Shader backed by a View tree unless supported. A recorded GraphicsLayer is not automatically a shader. Use a verified replay into a clipped layer with RenderEffect input or an explicit mapped Shader. On unsupported plumbing use fallback and identify the path.
- Compose interface starts with rememberGlassScene(policy), Modifier.glassSource(scene,id), GlassGroup(anchor,source,role), Modifier.glassInteraction(id), GlassSurface(pose,content), rememberGlassDiagnostics(). Host registers base art/list once. Put floating layers outside that recording. Dispose subscriptions and anchors via DisposableEffect. Read updated callbacks without restarting gestures. Drive draw and graphicsLayer from a single withFrameNanos loop per active scene. Avoid per-move coroutine launches and composing the list on each frame. Freeze upon lifecycle stop, clear transient input, rebuild mapping after attach and discard stale completions.

## Motion

1. Stable down in window space. Capture pointer ID and target bounds. Set lift target immediately even at d=0. For short radius r and displacement d define k=tanh(|d|/max(r,epsilon)), u=d/|d| with zero handling. Start at translation 0.28r k u, lift L=1.09 pressed, 1 released. Principal stretches a=L(1+0.16k), b=L/(1+0.12k). Reduce for groups and bounded cells. Change velocity response only after measuring the position-driven result. Clamp geometry to safe visual envelope, never clamp actual finger for cancellation.
2. Use symmetric deformation F=bI+(a-b)uuᵀ. Transform about centre plus translation. At zero use isotropic scale. Smooth tensor components or log-stretch and doubled-angle vector, avoiding ±π flips. Restore identity on release and constrain eigenvalues positive. Preserve glyph orientation, at most 0.7 of shell travel. Fix the hit box and draw glyph only once.
3. Each scalar solves x''+2ζωx'+ω²(x−goal)=0. Reuse existing analytic step for 0<ζ<1. For ζ=1, y=x−goal, c=v+ωy, y(t)=(y+ct)e^(−ωt), v(t)=(v−ωct)e^(−ωt). Do not pass critical values to legacy constructor. Start ω=30 rad/s, ζ=.80. For changed target, advance old solution to event time then change goal preserving x and v. Coalesce drawing, retain ordered input. Project velocity only along blocked normal at constraints. No resetting to a preset animation on regrab. After long suspension cancel and settle instead of simulating elapsed background time. Stop when translation <0.25 px, speed <2 px/s and relative deformation error <.001 for two frames. Test 30/60/90/120 Hz and irregular samples.
4. For merge use one window-space distance field. For distances A,B and smoothing h>0 use m=max(h−abs(A−B),0)/h, D=min(A,B)−h m²/4. At h=0 use min. Animate h from inter-edge gap with hysteresis, use deterministic ordering and a limited neighbour set. Separate at distant gaps, no persistent bridge across a touch-through space. If unequal radii cause bulging use a tangent Bézier neck with measured width. Bound union against safe areas. Derive one outline, one internal reflection and one outside shadow from D. Check area continuity and derivatives on split/rejoin.

## Optical pipeline

1. Acyclic base → source sample → optional diffusion → displaced transmission → tone/contrast → inner shading and opposing specular lobes → clipped light → sharp foreground. Outer shadow below the shell only. No second sampling of a rim. One scene generation per frame. Background changes invalidate visible regions even when finger stationary. Pad ROI for max displacement + filter support + shadow. Intersect with validated source, avoid stretched edge colours and clear newly exposed pixels.
2. For window p compute q=F⁻¹(p−centre−translation). Rounded box v=abs(q)−halfSize+radius. Dlocal=length(max(v,0))+min(max(v.x,v.y),0)−radius. Transform normal using F⁻ᵀ and normalize safely. Approximate signed px distance by Dlocal/max(length(F⁻ᵀ nLocal),epsilon). Clamp radius and handle centre, zero length and equal axes. Antialias over ~1 device px or measured derivative. Apply same coverage to displaced sample, inner shadow, light and foreground tint. A circle never receives the corners of a rectangle.
3. t=clamp(−D/band,0,1). Trial sample at p−n A 4t(1−t), band=.25–.35 short radius, A=.06–.10 radius rest, ≤.17 press. Transform that point to source after distortion. Test displacement sign, aliasing and magnification with grid before tuning. Preserve clear core. For rounded groups prevent a full clear hole at centre with a separate material-dependent diffusion floor.
4. Regular for reading and dense overlays. Start effective softness 10–18 dp plus controlled neutral wash. Clear for visually dominant media with sparse bold controls and enough local contrast, start 0–4 dp. Clear preference may lighten dock without clearing menus. Diffuse for passive caption panels. None for content. Progressive edge uses half/quarter resolution separable filtered levels with padded boundaries. Blend adjacent levels by smoothstep of distance into edge, retaining full resolution away from edge. Compare with masked single blur and reject sharp ghost lines or visible band joins. Avoid sparse radial taps forming polygons. No repeated blur of foreground.
5. Directional specular term max(0,n·l)^s, s≈4–12, weaker opposing lobe, density-correct inner bevel. Touch contribution exp(−|p−finger|²/(2σ²)), σ≈.6r, constrained to contour and driven by pressure state independent of translation. Start at contact, ease toward rest. Avoid full white wash. Validate alpha premultiplication, transparent boundaries, working colour space and gamut. Preserve source alpha intentionally. Compute contrast over a small low-frequency background estimate using shader-side or host-provided theme information. Use hysteresis and minimum residence for polarity changes. Never read screen pixels back to CPU in production. Stable wash for large lists. Explicit opaque contrast when no reliable signal.
6. API 33+ hardware and proven source permit AGSL. API 31–32 use supported diffusion and tonal fallback. Older, invalid, protected or software paths use tinted or opaque shapes. Isolate API-specific classes, verify on API 23 without linkage failures. Cache compilation per context, not per frame. On shader/resource failure release leases and latch reason for this generation, retry only on meaningful reset. Test rotation, low-memory trim, missing sources, blocked capture and shader compile failure.
