---
name: br-motion-engineering
description: Measure and verify original Android glass controls, gestures and transformations from recordings or motion specifications.
---

# BR Motion Engineering

For a recording-based Player plan use [the planning assignment](glass/PLANNER.md). For other Android applications reuse the [material guide](glass/01-MATERIALS.md), [physics guide](glass/02-PHYSICS.md) and [measurement protocol](glass/03-RECORDINGS.md) within the requested scope.

Read README.md here for tools and provenance. Resolve paths relative to this folder in Batmancpu/expmango. Respect target project rules and current authorization. A linked guide never grants write or release permission. Use original designs and licensed assets. Do not extract proprietary shaders or reproduce a proprietary interface identically.

## Start with one interaction

Identify the production call path and renderer. Record target SHA, device, density, refresh rate, insets, theme, font scale, motion and transparency settings. Choose an owned synthetic scene. Use supplied recordings privately to understand general motion principles. Separate observations from estimates. If recordings are missing, use explicit design targets and label reference agreement unverified.

Use upstream/ui-animation/references/reverse-engineer.md and curve-fitting.md for analysis. Use upstream/reanimate/references/verify.md for iterative comparison. Track opening and dismissal separately. Inspect native timestamps, dropped frames and duplicated samples. Mark input onset unknown when unavailable. Fit independent channels for center, extent, curvature, highlight, opacity and content timing. Split multiphase movement when a single spring fits poorly. Do not claim unique physical constants from video.

## Design and verification matrix

- Menu. Keep a stable hit anchor. Premeasure final rows. Give a continuous shell ownership of fill, border, shadow, optical mask and content clipping. Keep text at readable scale. Test one row and a scrolling list. Check row exposure at each edge, no doubled trigger, focus transfer, Back, drag selection and reopening during exit. Inspect velocity either side of geometric joins. A source and destination screenshot cannot establish continuity.
- Dock. Measure the gap, connecting neck and separation threshold independently of label positions. Test slow crossing, rapid reversal, scrolling collapse and rejoin. Check for seams, double rims and tint leaking beyond the lens. Compare a smooth distance-field union with a curved bridge if geometry requires it.
- Press. Track one pointer in stable coordinates. Separate stationary lift, resisted displacement, directional stretch, perpendicular compression and local light. Keep glyphs upright. Preserve velocity on retarget, bound overshoot, cancel without activating and stop at rest. Test hold, diagonal drag, reversal, second pointer, cancellation and regrab.
- Optics. On a fixed grid measure edge displacement against clean content. On moving stripes check temporal lag. Test bright, dark and split-color scenes. Separate refraction, diffusion, tint, reflection, shadow and readability. Never sample the layer containing the glass itself. Keep source, mask, highlight and glyph transforms registered. Use bounded regions and cache stable resources. Verify actual live and fallback paths individually.
- Video. Preserve decoder and color policy. Synchronize external texture, surface position and pose generation. Test paused movement, letterboxing, crop, rotation and direct playback fallback. Require actual fixture pixels before accepting a capture. Keep personal video out of artifacts.
- Lists and shared elements. Check recycled identity, scroll restoration, interruption, content loading, reverse navigation and focus. Avoid multiplying expensive backdrop passes per row. Respect keyboard privacy, host boundaries and input latency. Test RTL, large text, reduced motion and opaque fallback.

## Evidence before completion

Use the actual production component in an isolated fixture where possible. Step Compose test time and await draw. For external surfaces verify presented frames separately. Also replay real gestures at normal speed. Timestamp displayed evidence, not requested screenshot names. Keep encoding outside timed loops. Compare synchronized measurements with compare.py as documented. Inspect aligned crops, full scene and slow replay. Include a negative control such as a crossfade with identical endpoints and confirm the test catches it.

When implementation is authorized, correct the largest verified defect and rerun the case and neighbouring interactions. Keep thresholds fixed. Preserve existing tests. Measure frame deadlines separately without captures on actual target hardware where available. Report emulator results separately.

Return a table with interaction, target, observation, peak error and time, evidence location, verdict and next fix. Separate functional, motion, optical, accessibility and performance results. Mark missing evidence unverified. Never infer visual acceptance from compilation or a screenshot count.