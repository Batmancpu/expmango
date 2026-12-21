# Mango implementation ledger

Planning 2026-12-20. Baseline 422f361. Host analysis checks test_compare.py (five cases including expected mismatches) and test_timeline.py (two tests) passed. No new Android implementation or release. See [order](03-DELIVERY.md).

| ID | State | Missing proof |
|---|---|---|
| E0 | Verified at e5aea1e | API 35 lab test and rendered sequence |
| E1 | Verified at 3fe00ad | Scene ownership, tensor and mapping |
| E2 | Verified at 484428f | Pilot menu, component proof and first pin |
| E3 | Pending | Rail, Search, edges |
| E4 | Pending | Controls, sheets and transition |
| E5 | Pending | Isolation during asset swap |
| E6 | Pending | Video conformance |
| E7 | Pending | Reproducible package and fresh independent consumer |

After GO fetch both heads, read both ledgers, run the two Python checks then gradle :glass:testDebugUnitTest :glass:assembleRelease :glass:lintDebug in a compatible SDK environment. For each step append UTC date, SHA, mode, run URL, artifact ID, measurement, negative control, issues, published pin, matching Player batch, rollback pin and exact resume command. Keep compiled, rendered, inspected and verified separate.

## 2026-12-20 · W10 / E0 start
Player baseline 0ba6548976c97372e7acaf31de405548cd09647e, release v0.1.1580. Mango baseline 55041a6d04ea87430e9b5a9b68a5ffa98a74408d. Latest listed runs succeeded; no active runs in the inspected recent lists. Both host analysis suites passed (5 comparison cases, 2 timeline tests). Local Android SDK and Gradle unavailable. Added independent debug lab, mapped synthetic grid, source and fallback switches, frame count, initial API inventory and device test. Rendering and compilation await Actions. No engine pin accepted yet. Next: inspect exact-head Verify Mango Glass jobs and device result; inspect actual output before accepting E0. Rollback is 55041a6d04ea87430e9b5a9b68a5ffa98a74408d.

E0 run 50604871161 failed library metadata validation because AndroidX was not enabled for the new instrumentation dependencies. Added the required Gradle property. Device run was still active at inspection. Next verify the corrected exact SHA.

Library build, lint, demo compilation and host checks passed in 50605478673.
Earlier device run 50605127509 failed before tests. Logs show /dev/kvm was unavailable to the runner user and the action started with -accel off, which the emulator rejected. Enable KVM explicitly as Player CI does and require hardware acceleration. Rerun device and inspect captured sequence. No rendered acceptance or pin yet.

Run 50606414375 passed the actual PreviewHostTest on API 35 with KVM, including the missing-source negative control. The post-test capture failed because the test runner removed the lab app. Reinstall the debug APK before launching the capture session. Re-run and inspect the resulting video and still.

Run 50607080103 passed device assertions and launched the lab. Capture failed because the emulator action executes each script line in a separate shell, losing variables and background process ownership. Move capture into a single Bash script. Next verify and inspect the recorded sequence.

E0 passed [50607543173](https://github.com/Batmancpu/expmango/actions/runs/50607543173), including API 35 source-off negative control. Downloaded [lab](https://github.com/Batmancpu/expmango/actions/runs/50607543173/artifacts/17358008119), APK SHA-256 abccee2a4cf74fb520b3746adc3f85a6beb7ff63beeabfc6e85b33f1ed0aa48f, debug certificate SHA-256 71430f4cd6516916409a1f36c804e360ea4f2b2bd9d8d853a43e41a698f2884a. Debug keys may differ per runner. Reviewed the 8.04 s [gesture sequence](https://github.com/Batmancpu/expmango/actions/runs/50607543173/artifacts/17358662274). The live grid remained visible; elongated shape rotated with drag, motivating E1 tensor correction. No Player engine pin in B1.

E1 passed [50608468999](https://github.com/Batmancpu/expmango/actions/runs/50608468999) library and API 35 device checks. Downloaded [lab](https://github.com/Batmancpu/expmango/actions/runs/50608468999/artifacts/17358752304), SHA-256 19376abd015295bc6016987a0e33c68b1afc49b18b17c5d76d633faec2b494c4, debug signer SHA-256 792175781465461be6bb6b5c2de7cfc761cd9d6e40111d0028bebac9b2741bc6. Reviewed the [gesture recording](https://github.com/Batmancpu/expmango/actions/runs/50608468999/artifacts/17359012638). Debug signer varies between runners. E2 adds the continuous menu trajectory, Compose shell and synthetic pilot; verification pending. No Player pin accepted yet.

E2 initial run 50609208406 compiled and passed library checks but the pilot lacked a ViewTreeLifecycleOwner. Fixed the lab activity to use ComponentActivity. Run 50609566716 passed library checks; the device build hit Maven Central HTTP 429 before tests. Added bounded retry for dependency rate limiting only, preserving all tasks and failures. Corrected head verification remains pending.

Run 50609953664 still received HTTP 429 on the coroutine POM after all retries. Added the Google-hosted Maven Central mirror for kotlinx artifacts, retaining Maven Central as fallback. No test gates changed. Re-run on the new head.

Run 50610550654 resolved dependencies and built successfully. The device test could not find the merged List label. Added explicit accessible action descriptions and a recursive accessibility check with a tree dump on failure. Capture now runs before instrumentation and saves the accessibility tree and rest frame for diagnosis. Reverify before pinning.

Run 50611348824 captured the accessibility tree. Compose exposes the description on a child of the clickable button, so the test now resolves its clickable ancestor. The capture script now taps the measured tree bounds, replacing a device-size assumption that missed the trigger. Re-run the exact head and inspect the resulting motion.

Run 50611900067 reached the menu action and exposed a second Compose accessibility search limitation in the test's selection check. Use the same recursive tree traversal for selected text. Reviewed the [rendered sequence](https://github.com/Batmancpu/expmango/actions/runs/50611900067/artifacts/17360895180). Added an anchor-content slot to retain source glyphs during the first part of the morph. Reverify the corrected head.

E2 capture review showed a visual gap in source glyph handoff. Added the source-content slot and a bounded Regular material with outside shadow and a binomial diffusion kernel for menu surfaces. The next device run must validate AGSL execution and inspect the revised sequence.

E2 source integration adds an API 33 display-list host and bounded RenderEffect sampling adapter. The demo now records its actual base Compose canvas, with floating controls outside the source. This avoids per-frame bitmap readback. Hardware execution, source movement and fallback require verification on the next head.

Run 50612463781 passed the previous menu tests. Run 50612573447 passed library checks and device assertions but the capture started before Compose accessibility was ready. The capture now waits for the actual trigger node. The latest head adds recorded-source integration and requires fresh device validation.

Device runs 50613135812 and 50613236803 failed live-path assertions after introducing the new shader. Removed dynamic AGSL loops in favor of a generated fixed kernel and added renderer failure logs. The exact cause remains subject to device verification.

E2 passed library and API 35 device checks at 484428f777976f13b02e573e2432485ee8561b3d in [50613811128](https://github.com/Batmancpu/expmango/actions/runs/50613811128). Downloaded [lab APK](https://github.com/Batmancpu/expmango/actions/runs/50613811128/artifacts/17361555809), SHA-256 a96c59d7090831f7189e936b7e1f5253a428bce5daaf672ce27939f18691f566, debug signer SHA-256 8c7b5b1b6b8e597d0c85177010a2d22c912c0b1d861ed73797813edd6c5a3d7b. Reviewed [recording](https://github.com/Batmancpu/expmango/actions/runs/50613811128/artifacts/17361352051) and contact sheet for the grid, menu opening, scroll and dismissal. Missing-source negative control passed. Player B2 pins this immutable source commit; later ledger changes do not change the pin. Next E3, with E2 as rollback. Debug APK signing is runner-specific.

B2 consumer capture revealed clipped text during the menu return. Delay fixed-size row reveal until the moving contour approaches its destination; add monotonic and late-reveal checks. Reverify the lab and consumer before advancing.

## 2026-12-20 · E3 implementation checkpoint

Mango E2 text-handoff correction 3b41f39321379c1f9dbedec8a44615e7da48c732 passed library and API 35 checks [50617404227](https://github.com/Batmancpu/expmango/actions/runs/50617404227). Downloaded [debug lab](https://github.com/Batmancpu/expmango/actions/runs/50617404227/artifacts/17361704576), SHA-256 ea64697c4c604ff9ba82decadaae0aef61bb0062fab7905ce499f507f0a69aa1, debug signer SHA-256 5798cf80235bfc902d790a1da9a1edcdd154d9d380c75a567f86ebae25ebeb3e. Reviewed [rendered sequence](https://github.com/Batmancpu/expmango/actions/runs/50617404227/artifacts/17363255093). Player B2 uses this pin.
E3 adds measured rail collapse, visual bridge, committed selection, residual-only edge motion and single-editor handoff, Compose adapters and an offline rail lab. Added geometry, gap, edge decay and focus tests plus an instrumented lab. Compilation, device rendering, performance and capture review remain pending. Roll back to 3b41f39 if needed.

E3 run 50619193649 failed demo compilation because the lab lacked the activity-compose dependency. The engine modules compiled. Added the explicit dependency; rerun all library and device gates.

## 2026-12-20 · E3 device verification

Rail drag preview source ac506ae and source-off negative test be46020 passed library and API 35 device checks [50622290266](https://github.com/Batmancpu/expmango/actions/runs/50622290266). Reviewed [rail recording](https://github.com/Batmancpu/expmango/actions/runs/50622290266/artifacts/17363938577) and downloaded [debug lab](https://github.com/Batmancpu/expmango/actions/runs/50622290266/artifacts/17364338599). The lab verifies live, missing and restored source. Physical device timing remains unknown. A subsequent API adjustment exposes host cell semantics and selected state for the Player navigation adapter; reverify before pinning.

2026-12-20 · E3 pin 58063ee4156666e13d2b948da2bd4fcad20bc693 passed [library and device CI](https://github.com/Batmancpu/expmango/actions/runs/50623859646). Player B3 consumes this immutable revision.
E4 adds range, toggle, segment, sheet and shared crop primitives with a control lab and cancellation tests. Exact-head library, device and rendered sequence verification pending.

E4 CI 50630896601 failed on an unavailable activity opt-in annotation. Removed it and will reverify library and device.

E4 library compilation and unit checks passed in 50631155654. Device test found the range label on a separate ancestor from the adjustable semantics. Move the host modifier onto the actual control and reverify accessibility.

E4 visual review found the segment host expanded to the available screen height. Constrain it to 48 dp and verify rendered bounds and sheet capture.

Capture scripts now retry and validate finalized MP4 files after emulator recorder exit. The previous device run passed tests but failed transient recording transfer.

E4 passed library and API 35 device checks at 131dd4e610a0caff8f3999dac6fc5a3b18b8f6ef in [50634888395](https://github.com/Batmancpu/expmango/actions/runs/50634888395). Reviewed the [rendered control and sheet sequence](https://github.com/Batmancpu/expmango/actions/runs/50634888395/artifacts/17370180774). Downloaded the [lab APK](https://github.com/Batmancpu/expmango/actions/runs/50634888395/artifacts/17369707326), SHA-256 f00f751cdc0bf0c9094715253ad7b4684d740f747a2cb4e4f998affab9ec5ba5, debug certificate SHA-256 6149ef53562c08f43a9908a7ba36ce7f081522eb028768ca3ff00a9638841bb5. Player B4 pins this exact revision. Debug certificates are runner-specific.

E5 implementation adds generation-guarded source registration and provider storage, held-control artwork replacement tests and a four-frame lab capture. Exact-head verification and lab download are pending.

E5 passed [library and device verification](https://github.com/Batmancpu/expmango/actions/runs/50670877608) at b52b03a62e2000b8580234b6fa74f24bb6eb6376. Reviewed the four compositor frames for held artwork replacement. The [lab APK](https://github.com/Batmancpu/expmango/actions/runs/50670877608/artifacts/17383759308) has SHA-256 c0d236a1696c6eddcbb281341d5b388cd91bc7fdf8711d2735af8b5d15742767 and debug certificate SHA-256 5c4deb8000c144e652c9cdcb01e1fcbbed1f5b4e75c91a2cf9579d5828458f28. Debug signing is runner-specific. Player B5 pins b52b03a62e2000b8580234b6fa74f24bb6eb6376.

E6 adds the versioned video pose packet, generation gate, GLES 2D/external shader contract and synthetic video lab with Canvas-coordinate versus GL sample tests. Device conformance and rendered review pending.

E6 passed [library and device CI](https://github.com/Batmancpu/expmango/actions/runs/50673942699) at 8d0dffe4ad16244074768765e5e335e409663415 after a case-insensitive Android button label fix. Reviewed the paused, dragged and direct compositor frames. Canvas-coordinate and GLES sample tests passed. The [lab APK](https://github.com/Batmancpu/expmango/actions/runs/50673942699/artifacts/17384903030) has SHA-256 7661cef6217947b5491cc7019527f2544b4673a14c067cd7bd2a8287887f207e and debug signer SHA-256 0595f8f5cec2d5b9609957108198d31cf26651f6c1ba7abe1b7a0098a58502c1. Player B6 pins this revision.

[Download audit](https://github.com/Batmancpu/expmango/actions/runs/50675889553) verified the actual E4, E5 and E6 downloadable APKs with apksigner and SHA-256. The original library-job debug keys differed from the device-job keys. Future lab artifacts are uploaded directly from the device-verified build at 672623b8ee47f31af896136b449456232a0b4b8f.

The device-verified E6 [lab APK](https://github.com/Batmancpu/expmango/actions/runs/50675889553/artifacts/17386740557) is built at 672623b8ee47f31af896136b449456232a0b4b8f, SHA-256 490d103909c82c16933d34543d9da7b287d6275cde6bb56c23e4988eccf518f7, signer SHA-256 386c29940f904c35fff1075e15e2ee66e69679fc98ab8a9c1ddd71618ff5d3fd. This is the preferred E6 pin for Player B6.

E7 adds local Maven publications, checksums, an independent sample, binary compatibility and version-switch tests, and a component gallery. Clean-consumer and device verification pending.

E7 passed library, device, download audit and clean-consumer CI at 096a3aca72480801911cd73e5516e9c5a9cb310a in [50677476771](https://github.com/Batmancpu/expmango/actions/runs/50677476771). The standalone sample resolved 0.8.0, the prior-source compatibility fixture, then 0.8.0 in a clean cache. A Java binary probe ran against both. The [Maven bundle](https://github.com/Batmancpu/expmango/actions/runs/50677476771/artifacts/17386961871) includes AARs, sources, metadata, checksums and notices. The [device-verified lab APK](https://github.com/Batmancpu/expmango/actions/runs/50677476771/artifacts/17387356068) has SHA-256 006e88ff30396aafca44d3b0ff8aa72a0c7fdaa799b7e8be94e2c31529f8c032 and signer SHA-256 c72b8b3da36451a21c9c8773d0eb164798f8e7e62513d03bc03f2e7372292176. Player B7 can pin this revision.

Player B4 integration at a7800b0858dbd64a5e429988fa5763c5bcce0b0e pins E4 131dd4e610a0caff8f3999dac6fc5a3b18b8f6ef for settings and secondary sheets. Player verification is in progress. E5–E7 remain available as independent verified revisions.

The shared track layout now honors caller constraints and keeps its accessibility action on the same node. A compact switch regression covers the constrained width. [Verification](https://github.com/Batmancpu/expmango/actions/runs/50698262024) passed library, clean-consumer, device and prior-download audit. [Lab APK](https://github.com/Batmancpu/expmango/actions/runs/50698262024/artifacts/17395616953), debug signer SHA-256 cce259a86715749d9e19c21f6af646ec587355083fe684eb27bc012c5c896576. Player B4 pins 8e67f6b2d7ff387c46bbfb04d3ebbbf3bb5ad18d.

Player B4 passed [full device and offline gates](https://github.com/Batmancpu/Player/actions/runs/50725576219) at the consumer pin 8e67f6b2d7ff387c46bbfb04d3ebbbf3bb5ad18d. [v0.1.1861](https://github.com/Batmancpu/Player/releases/download/v0.1.1861/brrPlayer-release-1861.apk) passed public download, permanent signer and in-place 1751 → 1861 verification in [50727900829](https://github.com/Batmancpu/Player/actions/runs/50727900829). Player B5 is verifying metadata and artwork integration against the same immutable pin.

## Paused at owner request — 2026-12-21
The owner requested an immediate pause. E0–E7 remain verified and the Player consumer pin remains 8e67f6b2d7ff387c46bbfb04d3ebbbf3bb5ad18d. B4 v0.1.1861 passed [public upgrade verification](https://github.com/Batmancpu/Player/actions/runs/50727900829). B5 is unshipped and its latest poster-sheet fix at Player 040e2f876151de70cc3ef1be7e586c971696665b is awaiting [verification](https://github.com/Batmancpu/Player/actions/runs/50733618480). Previously dispatched checks may finish. Do not resume integration, dispatch or publish until the owner gives a new GO. B6/B7 remain pending.
