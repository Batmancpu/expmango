# ChatGPT assignment · brrPlayer glass and interaction plan

**Purpose** — Turn the owner’s private Apple TV app and Android brrPlayer recordings, current code and published engineering guidance into a self-contained implementation plan. Leave production untouched. The owner will give your handoff to a separate AI later. If you are reading this as a reference outside that assignment, follow the current user's scope.

## Read and establish the baseline

Resolve this folder in Batmancpu/expmango at the revision supplied by the owner. If on main, record the resolved commit. Read [Motion Lab](../SKILL.md), [tool notes](../README.md), [material decisions](01-MATERIALS.md), [motion and optics](02-PHYSICS.md), [recording method](03-RECORDINGS.md) and [Player code map](04-PLAYER.md). Use the bundled [Reanimate analysis](../upstream/reanimate/references/analysis.md), [verification](../upstream/reanimate/references/verify.md) and [UI Animation](../upstream/ui-animation/SKILL.md) methods where applicable. Native Android assessment takes precedence over browser-specific instructions. Upstream setup scripts are optional. Do not upload private footage, run unreviewed installers or infer observations from missing tools.

Read Batmancpu/Player main, AGENTS.md, relevant current context, handoff, visual contracts, implementation ledgers, active code, test fixtures, workflows and release state. Record the SHA, version and any parallel changes. Keep EXP Mango, brrMusic and Liquid read-only. Do not interrupt another agent. The current task authorizes planning documents in Player only. No app, build, CI configuration, publishing, plugin or signing changes. Use the repository’s required short context entries for documentation where applicable.

## Repository ownership

Read [the engine roadmap](../../ENGINE.md) and inspect the current glass module. EXP Mango is the central Android engine. In 04-ENGINEERING.md and 05-WORK.md explicitly divide reusable implementation in Batmancpu/expmango from integration in Batmancpu/Player. Define public APIs, dependencies, version pinning, sample host, acceptance, migration and rollback. The future implementation prompt must name both repositories and avoid copying the engine into Player. Planning writes remain confined to Player.

## Produce evidence before prescribing changes

- Inspect all available relevant recordings in this chat. Use the recording guide to create an interval index, then study the transitions at full temporal resolution where available. Include surprising behaviors and omissions beyond the owner's examples. Use timestamps and confidence. No private images, personal information or copied Apple assets in the repository.
- For every material matrix row reconcile four things independently: reference behavior, observed phone behavior, behavior supported by current source, and desired original BR behavior. Identify versions, settings and unmatched examples. Do not report an old defect as current until confirmed. If evidence is unavailable, record the exact gap and a verification experiment. Continue independent work. Never claim a complete recording review when clips could not be opened.
- Extract applicable interaction principles. Preserve the Player brand, existing user settings, original design and Android ergonomics. Avoid an indistinguishable copy of proprietary UI. Keep content, optical material and feedback separate. Describe the intended feel in testable terms. Distinguish sourced design guidance from observation, inference and proposed tuning.
- Trace production calls and tests. Challenge the existing approach where evidence warrants it. Compare reuse, adaptation and replacement against measured cost and maintainability. Audit license and privacy before proposing a dependency. Keep the actual target OPPO Reno10 5G CPH2531, Android 15, ARM64, non-root, and its thermal and battery limits in scope.

## Save the plan

Use **Batmancpu/Player**, branch **main**, folder **docs/phone-parity/glass-experience/**. Preserve existing work. If already occupied, update the same plan only where appropriate or use a clearly versioned subdirectory. Use links relative to the final folder. Do not leave the plan only in chat.

| File | Required output |
|---|---|
| README.md | Priorities, design rationale, scope, source SHA, reading order, dependencies, milestones, open items, acceptance and explicit planning-only status |
| 01-EVIDENCE.md | Anonymous recording manifest, full interval index, relevant timestamp pairs, normalized landmarks with uncertainty, coverage gaps, conflicting evidence and findings beyond the request |
| 02-SURFACES.md | Full screen-by-state decision matrix, glass and no-glass decisions, content hierarchy, edge falloff, contrast, groups, foreground, source sampling, fallback and accessibility |
| 03-INTERACTIONS.md | Per-interaction geometry, trigger, input ownership, timing tracks, physical model, optical response, interruption, reverse, cancellation, nested gestures and semantics. Include diagrams or numeric trajectories when useful |
| 04-ENGINEERING.md | Verified production files and symbols, current render graph, shared contracts, platform adapters, state transitions, cost controls, prior art, licenses, alternatives, chosen decisions and rollback |
| 05-WORK.md | Ordered tasks with unique IDs, dependencies, evidence links, specific changes, non-goals, test names, expected results, failure modes and completion criteria |
| 06-VERIFICATION.md | Synthetic fixture recipes, action sequences, tolerances and rationale, false-positive controls, required artifacts, regression and device matrix, privacy, optimized builds and release boundaries |
| STATUS.md | Planning completion, pending implementation tasks, evidence still required and exact resume action. No implementation boxes prechecked |
| NEXT_AGENT_PROMPT.md | Standalone copyable prompt for the future implementation agent, exact repository and plan link, reading order, first concrete action, scope, verification, permission boundaries and completion report |

### Required depth

For each significant interaction specify what changes independently, what must stay stable, and which renderer owns each visible pixel. Include the full opening and closing paths. Check whether independent timing, masking, shared geometry, custom drawing or a platform primitive best serves each effect. Cover pressed stillness, diagonal stretch, rapid reversal, regrab, gesture cancellation, touch illumination, menu expansion from grouped buttons, row selection, dock split and rejoin, Search and IME, pinned titles, list boundaries, poster navigation, video controls, captions and sheets. Include reduced effects and failure modes. Avoid making speculative estimates mandatory.

Use traceable IDs, for example E07 → S03 → I04 → W12 → V08. Every observed discrepancy needs a decision to fix, preserve, verify, defer with a reason or exclude. Every task must have an acceptance test capable of failing when its intended behavior is missing. Include at least one worked interaction from available evidence end to end. A plausible formula, green CI or endpoint screenshot alone does not verify motion. The implementer must be able to proceed without access to the original chat wherever evidence supports it.

### Finish and hand off

Check links, cross-references, conflicts, orphan findings, task coverage and privacy. Recheck main before saving. Use a fast-forward documentation-only commit and avoid triggering a release. No force push or cancellation of existing runs. Verify the actual saved files at their commit. If permission or tools prevent saving, provide the complete documents privately and state exactly what remains unsaved.

Return a short findings summary, recordings covered and gaps, GitHub commit and plan links, and the complete contents of NEXT_AGENT_PROMPT.md in one copyable block. The future prompt should instruct the next agent to implement the approved plan once authorized, recheck newer changes, preserve tests, privacy, user data, app identity and signing, inspect real frames, iterate and report unresolved differences. Do not infer authorization to publish from a planning request. Stop after the verified planning handoff.
