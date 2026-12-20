# Engine scope and acceptance

Current preview includes a Kotlin damped spring, press target, Canvas rounded lens with an explicit shader source, directional rim, touch light and opaque fallback. The Android runtime has no dependency on the analysis toolkit. The following backlog belongs in EXP Mango, with the target app supplying adapters and real usage. None of these milestones is accepted by the presence of this document.

1. Establish a synthetic Android demo and test host. Check AGSL compilation, hardware and fallback modes, lifecycle, moving grids, masks and performance. Keep it separate from the library.
2. Build reusable source registration and Compose bindings, frame clock, interaction ownership, interruption, cancellation, reduced motion, accessibility and diagnostics. Prove no recursive sampling. Stable callbacks and no idle rendering.
3. Implement material roles, adaptation, bounded diffusion, calibrated distortion, edge falloff, tint, shadows and contrast policies. Validate against bright, dark and moving content.
4. Implement shape and motion primitives for shared outlines, split and merge, glyph masks and velocity-preserving handoffs. Pilot an anchored menu from a button including reverse and list scrolling.
5. Deliver reusable buttons, toggles, segmented controls, tabs and selection lens, floating Search and IME coordination, scroll edges, headings, row feedback, sliders, popovers, sheets, and shared transitions. Use the [surface matrix](motion-lab/glass/01-MATERIALS.md) for coverage.
6. Provide an optional video pose and mask contract. Keep decoder ownership and protected media in consumers. Test surface transforms, paused redraws and direct fallback.
7. Verify against [measurement protocol](motion-lab/glass/03-RECORDINGS.md), add sample integration and compatibility matrix, version API and artifacts, document upgrade and rollback by immutable revision. Keep rendering and analysis tool dependencies separate. No automatic publication.

Use [physics](motion-lab/glass/02-PHYSICS.md) and [Player case study](motion-lab/glass/04-PLAYER.md) as inputs. Evaluate existing code licenses before adoption. Keep the core independent of any app repository.
