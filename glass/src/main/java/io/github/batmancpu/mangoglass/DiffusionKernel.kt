package io.github.batmancpu.mangoglass

/** Generate a fixed kernel for AGSL implementations that reject shader loops. */
internal fun diffusionKernel(): String = (-2..2).flatMap { y ->
    (-2..2).map { x ->
        fun weight(n: Int) = when (kotlin.math.abs(n)) { 0 -> 6; 1 -> 4; else -> 1 }
        val weight = weight(x) * weight(y) / 256.0
        "filtered += source.eval(uv + float2(${x}.0, ${y}.0) * softness * 0.5) * half($weight);"
    }
}.joinToString("\n")
