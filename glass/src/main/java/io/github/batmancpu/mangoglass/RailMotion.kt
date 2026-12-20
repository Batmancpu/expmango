package io.github.batmancpu.mangoglass

import kotlin.math.*

/** Measured cells stay in window coordinates. Selection never changes the host's committed key. */
data class RailCell(val key: Long, val bounds: Region, val alpha: Float = 1f)
data class RailPose(
    val selected: Region, val cells: List<RailCell>, val collapse: Float,
    val detached: Region?, val bridge: Region?, val committed: Long,
) {
    /** Only visible cells receive input, including when the bridge is painted. */
    fun hit(x: Float, y: Float): Long? =
        (cells.firstOrNull { it.alpha >= .5f && it.bounds.contains(x,y) }?.key)
            ?: detached?.takeIf { it.contains(x,y) }?.let { SEARCH_KEY }
    companion object { const val SEARCH_KEY = Long.MIN_VALUE }
}

object RailMotion {
    private fun mix(a: Float, b: Float, t: Float) = a+(b-a)*t
    private fun mix(a: Region, b: Region, t: Float) = Region(
        mix(a.left,b.left,t), mix(a.top,b.top,t), mix(a.right,b.right,t), mix(a.bottom,b.bottom,t))
    private fun unit(t: Float) = if (t.isFinite()) t.coerceIn(0f,1f) else 0f

    /** compact and search bounds are host measurements at the current inset and layout direction. */
    fun pose(cells: List<RailCell>, committed: Long, previewIndex: Float, collapse: Float,
             compact: Region, searchRest: Region, searchDetached: Region): RailPose {
        require(cells.isNotEmpty() && cells.all { it.bounds.valid } && cells.map { it.key }.distinct().size == cells.size)
        require(compact.valid && searchRest.valid && searchDetached.valid && cells.any { it.key == committed })
        val c = unit(collapse)
        val index = if (previewIndex.isFinite()) previewIndex.coerceIn(0f,(cells.size-1).toFloat()) else
            cells.indexOfFirst { it.key == committed }.toFloat()
        val first = floor(index).toInt()
        val last = ceil(index).toInt()
        val selected = mix(cells[first].bounds,cells[last].bounds,index-first)
        val committedIndex = cells.indexOfFirst { it.key == committed }
        val compactCells = cells.mapIndexed { i, cell ->
            val target = if (i == committedIndex) compact else {
                val x=compact.centerX; val y=compact.centerY
                Region(x-.05f,y-.05f,x+.05f,y+.05f)
            }
            RailCell(cell.key,mix(cell.bounds,target,c),if (i == committedIndex) 1f else 1f-c)
        }
        val group = Region(compactCells.minOf { it.bounds.left },compactCells.minOf { it.bounds.top },
            compactCells.maxOf { it.bounds.right },compactCells.maxOf { it.bounds.bottom })
        val search = mix(searchRest,searchDetached,c)
        val gap = max(0f,max(search.left-group.right,group.left-search.right))
        val reach = min(group.radius,search.radius)*.7f
        val bridge = if (reach > 0f && gap < reach && c > 0f && c < 1f) {
            val left = min(group.right,search.right)
            val right = max(group.left,search.left)
            val half = min(group.radius,search.radius)*.45f*(1f-gap/reach)
            val y = (group.centerY+search.centerY)/2
            Region(left-half,y-half,right+half,y+half).takeIf { it.valid }
        } else null
        return RailPose(mix(selected,compact,c),compactCells,c,search,bridge,committed)
    }

    /** Signed distance smooth union. A zero smoothing radius produces a hard union. */
    fun unionDistance(a: Float, b: Float, smoothing: Float): Float {
        if (!a.isFinite() || !b.isFinite()) return Float.POSITIVE_INFINITY
        if (!smoothing.isFinite() || smoothing <= 0f) return min(a,b)
        val m = max(smoothing-abs(a-b),0f)/smoothing
        return min(a,b)-smoothing*m*m/4f
    }
}
