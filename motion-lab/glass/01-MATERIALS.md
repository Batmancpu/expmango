# 1 · Choose the surface before choosing the effect

Use this as a decision guide for an original Android media experience. Apple’s public talks explain behavior and hierarchy. The assignments and measurements below are BR design proposals. They do not establish Apple's internal constants, shader implementation or the behavior of a particular recording.

## Published principles

- [Apple, Meet Liquid Glass](https://developer.apple.com/videos/play/wwdc2025/219/) describes a distinct control and navigation layer. Keep scrolling content readable. Avoid nested glass and mixing Regular and Clear within one treatment. Regular adapts to surroundings. Clear is for rich media where dimming is acceptable and overlaid elements are bold and bright. Touch illumination starts at contact. Shape informs rim light. Small controls may switch contrast polarity. Large regions should remain stable.
- [Apple, Get to know the new design system](https://developer.apple.com/videos/play/wwdc2025/356/) discusses hierarchy, concentric shapes, spacing, navigation and scroll edges. Prefer soft edges on phones. A harder boundary is useful under dense pinned content or unbacked controls. Do not stack the two effects.
- [Apple, Build a SwiftUI app with the new design](https://developer.apple.com/videos/play/wwdc2025/323/) demonstrates grouping, tab minimization, contextual and dedicated search, button-origin presentations, inset partial sheets and increased opacity at full height. The examples are possible system behaviors. They do not prove TV uses a particular one.
- [Apple, WWDC26 updates](https://developer.apple.com/videos/play/meet-with-apple/277/) describes changes to readability, user-adjustable material intensity and responsive layout. Record OS, app version, idiom, tint, motion, contrast and accessibility settings when known. Unknown settings stay unknown. Use the user's current phone footage to resolve specific choreography. Keep tablet, tvOS, other players and older builds in separate evidence groups.
- [Apple, Animate with springs](https://developer.apple.com/videos/play/wwdc2023/10158/) explains interactive motion and velocity. Apply the principles independently in Android. Use original artwork, typography, color, silhouettes and grouping. Preserve brrPlayer identity.

## Decision order

1. Is this persistent content? Keep it clear of lens effects. For contrast on art use a local tonal gradient or an ordinary filled surface.
2. Does content move behind a pinned title or toolbar? Use one graduated edge treatment on the content behind it. Render text, glyphs and system bars sharply above.
3. Does the user operate a floating control? Prefer a shared adaptive material per related group. Subcontrols inside use selection fills, masks or lighting within that same material. A combined optical pass may model lens depth without sampling a previous glass result.
4. Is this an immersive media control meeting all three Clear conditions? Evaluate that variant for the coherent group. If labels, dense menus or contrast make it unsuitable, use Regular throughout that state. Where a mode changes, coordinate the whole material transition. Never rely on the movie being dark.
5. Is background sampling unsafe, disabled or too expensive? Use a legible opaque or shaded treatment. Respect reduced motion, contrast and transparency independently. Do not turn a user setting back on during recovery.

## Coverage matrix

For every row, the planner records actual route and source owner, evidence IDs, chosen treatment, mode changes, exception and test. Mark absent or unobserved separately. Do not invent product features to fill the matrix.

| Surface | Default treatment and transitions | Failure to look for |
|---|---|---|
| Home and Library headings | Prominent baseline-aligned type in content. On scroll, transfer hierarchy into the pinned title region. Drive from consumed scroll distance and inset-aware geometry. | Two titles simultaneously readable, blurred status glyphs, heading trapped in a capsule |
| Top status area, toolbar and bottom edge | Live soft falloff only where content runs under chrome. Keep Android insets and cutout safe. Allow stronger separation for dense pinned text. | Fixed black shelf, repeated blur, uncovered seams, veil at rest over empty space |
| Back, profile, overflow, toolbar groups | Group related actions by spacing and function. Use one shell per logical cluster and an independent hit region per action. Give primary actions semantic tint. | Independent bubbles around every icon, clipping on long labels, low contrast on white art |
| Expanded tabs and selected lens | One adaptive carrier, stable destinations, independently moving selection mask. Derive icon and label coverage from the same geometry. Preserve selected vs pressed states. | Tint jumps before lens crosses, magnified fuzzy icon, neighbor movement on hold |
| Compact tabs and separate Search | Scroll-driven contraction, controlled split and rejoin, stable selected route and consistent touch targets. Coordinate any accessory with the bar. | Abrupt replacement, doubled rims, premature split, inaccessible destination on reversal |
| Search entry and keyboard | Decide dedicated search destination versus contextual field from recordings. For Player check charcoal rest, floating transition, caret, cancel, query retention, IME insets and Back before navigation. | Keyboard opens twice, field jumps through the dock, results lose position, text refracts |
| Rows, lists, dividers, history, settings groups | Ordinary content with typography, spacing, quiet grouping fills and separators. A selected row gets local state feedback. Pinned section labels can use a single edge. | Per-row blur passes, scrolling contrast flicker, recycled highlight attached to wrong item |
| Hero, posters, shelves, cast, episodes | Keep art sharp and correctly cropped. Use a bounded scrim or subtle local diffuse backing where a caption crosses busy artwork. Keep synopsis, progress and metadata legible. | Stretched hero during swipe, blurred whole still, poster placeholder flash, moving row height |
| Poster to Details and reverse | Stable item ID, retained image and crop trajectory, coordinated title and chrome, preserved scroll. Use a graceful alternative if the source disappeared. | Two posters, temporary black rectangle, wrong episode on return, aspect distortion |
| Small buttons, segmented controls, toggles | Interaction lift, localized specular response and resisted travel. Preserve a stable hit target. Inline controls on existing glass use fill and foreground contrast. | Whole group scales on touch, glyph rotates with lens, command triggered after cancel |
| Slider, scrubber, volume, brightness | Separate value, thumb pose and overscroll feedback. Clamp actual value while allowing bounded elastic travel. Show feedback at limits. | Wrong physical side, double dispatch, seek on cancel, track loses registration |
| Menu, popover, nested actions | Source-owned transition to one adaptive reading surface. Clip measured rows to its outline, maintain check gutter and focus. Nested pages resize within it. | Content outside shell, visible sibling, exposed trigger, scaling text, dead first tap |
| Partial and full sheets | Inset partial panel, aligned corner insets, gradual transition toward opaque reading surface as it expands. Coordinate handle, header, child scroll and drag. | Background moves under modal input, second veil, hard switch at a detent |
| Fullscreen playback and previews | Test live, paused and direct paths. Preserve captions, letterboxing and clean video when chrome hides. Use clear optics only when the group qualifies. | Black sampled video, persistent dim, caption collisions, frozen reflections, decoder restart |
| Loading, empty, error, popups, focus and accessibility | Preserve geometry during late content, deterministic fallback, meaningful focus order, scalable labels and clear disabled state. | Missing actions, invisible focus, motion required to understand selection |

## Separate the blur functions

For each case specify source, crop, mask, strength as a function of state, output compositing order and fallback. Do not infer a blur radius from a compressed screen recording alone.

- **Scroll edge** fades detail progressively toward the system edge. Compare sharp content, a masked constant-radius blur, and a true multi-scale blur on scrolling lines. Use the least costly treatment that passes. A fading blurred layer can leave a sharp ghost.
- **Lens** bends detail in a narrow rim with a clearer center. Verify line displacement on a known grid. Brightening or blur alone cannot move a line.
- **Reading surface** suppresses distracting detail under text with diffusion and tonal wash. Check local contrast on alternating black and white bands, including during entrance.
- **Art extension** uses independent, aspect-preserving artwork behind a bounded content area. Never stretch the active movie or reuse a previous title's art to mask a gap.
- **Scrim** adjusts luminance with no displacement. Verify it disappears with hidden controls. Do not count it as live refraction.

For the final plan, specify which rows deliberately receive no glass and explain why. Check that grouped corner radii follow the actual visible inset, that margins remain deliberate near cutouts and that icons and tappable regions need not have the same diameter.
