# Mango Glass preview delivery

The local Maven repository contains `glass` and `glass-compose` under group
`io.github.batmancpu.mangoglass`. Preview version 0.8.0 requires Android API 23
for fallback rendering, API 33 for live recorded-source refraction, and a
hardware-accelerated window. Kotlin 2.0.21, AGP 8.9.1, Compose 1.7.6 and
JDK 17 are the tested build versions. The host owns data, navigation, textures,
and signing. The library carries the MIT notice.

Download the versioned repository artifact from the verification run and verify
`sha256sum --check SHA256SUMS`. Configure a Maven repository pointing at the
extracted directory and add `io.github.batmancpu.mangoglass:glass-compose:0.8.0`.
The standalone sample demonstrates the full setup. Alternatively pin the
verified Git revision as a submodule and include the two Android library projects.
Never use a floating branch for a production build.

Preview API changes are documented in the changelog. Keep existing signatures
and units where possible. A breaking change requires a new preview version and
a migration note. To roll back, restore the previous immutable pin or repository
version and its adapter. Persisted application state remains owned by the host.
The compatibility CI fixture builds the prior revision as 0.7.0-compat solely
for binary and pin-switch testing. It is not a public release.
