package com.elfali.cekim.lines

import java.util.PriorityQueue


/** Cheapest 8-connected path on a cost grid, step cost = length · mean of the two cells (skimage route_through_array, geometric). */
object PathTracer {
    fun route(cost: FloatArray, w: Int, h: Int, from: Int, to: Int): IntArray {
        val dist = FloatArray(cost.size) { Float.POSITIVE_INFINITY }
        val prev = IntArray(cost.size) { -1 }
        val done = BooleanArray(cost.size)
        val q = PriorityQueue<Long>(1024)
        fun key(d: Float, i: Int) = (java.lang.Float.floatToIntBits(d).toLong() shl 32) or i.toLong()
        dist[from] = 0f; q.add(key(0f, from))
        val dx = intArrayOf(-1, 0, 1, -1, 1, -1, 0, 1)
        val dy = intArrayOf(-1, -1, -1, 0, 0, 1, 1, 1)
        while (q.isNotEmpty()) {
            val k = q.poll()
            val i = (k and 0xFFFFFFFFL).toInt()
            if (done[i]) continue
            done[i] = true
            if (i == to) break
            val x = i % w; val y = i / w
            for (n in 0..7) {
                val xx = x + dx[n]; val yy = y + dy[n]
                if (xx < 0 || yy < 0 || xx >= w || yy >= h) continue
                val j = yy * w + xx
                if (done[j]) continue
                val len = if (dx[n] != 0 && dy[n] != 0) 1.4142135f else 1f
                val nd = dist[i] + len * 0.5f * (cost[i] + cost[j])
                if (nd < dist[j]) { dist[j] = nd; prev[j] = i; q.add(key(nd, j)) }
            }
        }
        if (prev[to] == -1 && to != from) return intArrayOf(from, to)
        val path = ArrayList<Int>()
        var c = to
        while (c != -1) { path.add(c); if (c == from) break; c = prev[c] }
        path.reverse()
        return path.toIntArray()
    }

    /**
     * Cheapest path from [from] to whichever [target] pixel is reached first (skimage MCP_Geometric with
     * find_all_ends=False). Infinite cost cells are walls. Null if no target can be reached.
     */
    fun routeToAny(cost: FloatArray, w: Int, h: Int, from: Int, target: BooleanArray): IntArray? {
        val dist = FloatArray(cost.size) { Float.POSITIVE_INFINITY }
        val prev = IntArray(cost.size) { -1 }
        val done = BooleanArray(cost.size)
        val q = PriorityQueue<Long>(1024)
        fun key(d: Float, i: Int) = (java.lang.Float.floatToIntBits(d).toLong() shl 32) or i.toLong()
        dist[from] = 0f; q.add(key(0f, from))
        val dx = intArrayOf(-1, 0, 1, -1, 1, -1, 0, 1)
        val dy = intArrayOf(-1, -1, -1, 0, 0, 1, 1, 1)
        var hit = -1
        while (q.isNotEmpty()) {
            val k = q.poll()
            val i = (k and 0xFFFFFFFFL).toInt()
            if (done[i]) continue
            done[i] = true
            if (target[i] && i != from) { hit = i; break }
            val x = i % w; val y = i / w
            for (n in 0..7) {
                val xx = x + dx[n]; val yy = y + dy[n]
                if (xx < 0 || yy < 0 || xx >= w || yy >= h) continue
                val j = yy * w + xx
                if (done[j] || !cost[j].isFinite()) continue
                val len = if (dx[n] != 0 && dy[n] != 0) 1.4142135f else 1f
                val nd = dist[i] + len * 0.5f * (cost[i] + cost[j])
                if (nd < dist[j]) { dist[j] = nd; prev[j] = i; q.add(key(nd, j)) }
            }
        }
        if (hit < 0) return null
        val path = ArrayList<Int>()
        var c = hit
        while (c != -1) { path.add(c); if (c == from) break; c = prev[c] }
        path.reverse()
        return path.toIntArray()
    }
}
