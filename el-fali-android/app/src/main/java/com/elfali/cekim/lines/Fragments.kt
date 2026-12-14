package com.elfali.cekim.lines

import kotlin.math.sqrt

/**
 * Skeleton → line pieces (iskelet_graf.py): cut the skeleton at junctions, then glue the branches that meet at
 * a junction and continue straight through it. Each piece is a list of pixel indices (row-major).
 */
object Fragments {
    fun of(skel: BooleanArray, w: Int, h: Int, minPx: Int = 6, mergeCos: Float = 0.6f): List<IntArray> {
        val nb = IntArray(8)
        val junction = BooleanArray(skel.size)
        for (i in skel.indices) if (skel[i]) {
            var c = 0
            val k = Skeleton.neighbours8(i, w, h, nb)
            for (j in 0 until k) if (skel[nb[j]]) c++
            if (c >= 3) junction[i] = true
        }
        val jd = Skeleton.dilate3(junction, w, h)
        val branch = BooleanArray(skel.size) { skel[it] && !jd[it] }
        val lab = IntArray(skel.size)
        val nBranch = Skeleton.label(branch, w, h, lab)
        val members = Array(nBranch + 1) { ArrayList<Int>() }
        for (i in lab.indices) if (lab[i] > 0) members[lab[i]].add(i)
        val branches = ArrayList<IntArray>()
        for (b in 1..nBranch) if (members[b].size >= 2) branches.add(order(members[b], w, h))

        // Junction clusters (grown once more, like the Python version).
        val jl = IntArray(skel.size)
        Skeleton.label(Skeleton.dilate3(jd, w, h), w, h, jl)
        data class End(val branch: Int, val vx: Float, val vy: Float)
        val ends = HashMap<Int, ArrayList<End>>()
        for ((bi, d) in branches.withIndex()) {
            for (side in 0..1) {
                val u = if (side == 0) d[0] else d[d.size - 1]
                val inner = if (side == 0) d[minOf(6, d.size - 1)] else d[maxOf(d.size - 7, 0)]
                val j = jl[u]
                if (j == 0) continue
                val vx = (u % w - inner % w).toFloat(); val vy = (u / w - inner / w).toFloat()
                val n = sqrt(vx * vx + vy * vy)
                if (n == 0f) continue
                ends.getOrPut(j) { ArrayList() }.add(End(bi, vx / n, vy / n))
            }
        }
        val parent = IntArray(branches.size) { it }
        fun find(a: Int): Int { var x = a; while (parent[x] != x) { parent[x] = parent[parent[x]]; x = parent[x] }; return x }
        for (lst in ends.values) {
            data class Pair3(val c: Float, val a: Int, val b: Int)
            val pairs = ArrayList<Pair3>()
            for (a in lst.indices) for (b in a + 1 until lst.size) {
                if (lst[a].branch == lst[b].branch) continue
                pairs.add(Pair3(-(lst[a].vx * lst[b].vx + lst[a].vy * lst[b].vy), a, b))
            }
            pairs.sortByDescending { it.c }
            val used = HashSet<Int>()
            for (p in pairs) {
                if (p.c < mergeCos || p.a in used || p.b in used) continue
                used.add(p.a); used.add(p.b)
                parent[find(lst[p.a].branch)] = find(lst[p.b].branch)
            }
        }
        val groups = LinkedHashMap<Int, ArrayList<Int>>()
        for (bi in branches.indices) groups.getOrPut(find(bi)) { ArrayList() }.addAll(branches[bi].toList())
        return groups.values.map { it.toIntArray() }.filter { it.size >= minPx }
    }

    /** Walks a branch from one end to the other (prefers 4-neighbours). */
    fun order(pix: List<Int>, w: Int, h: Int): IntArray {
        val set = HashSet(pix)
        val nb = IntArray(8)
        fun around(p: Int): List<Int> { val k = Skeleton.neighbours8(p, w, h, nb); return (0 until k).map { nb[it] }.filter { it in set } }
        val start = pix.firstOrNull { around(it).size <= 1 } ?: pix[0]
        val path = ArrayList<Int>(); val seen = HashSet<Int>()
        path.add(start); seen.add(start)
        while (true) {
            val last = path.last()
            val next = around(last).filter { it !in seen }
                .minByOrNull { kotlin.math.abs(it % w - last % w) + kotlin.math.abs(it / w - last / w) } ?: break
            path.add(next); seen.add(next)
        }
        return path.toIntArray()
    }

    /** The two pixels farthest apart (sampled), as indices. */
    fun farthestPair(pix: IntArray, w: Int): IntArray {
        val step = maxOf(1, pix.size / 300)
        val s = pix.filterIndexed { i, _ -> i % step == 0 }
        var best = -1f; var a = s[0]; var b = s[0]
        for (i in s.indices) for (j in i + 1 until s.size) {
            val dx = (s[i] % w - s[j] % w).toFloat(); val dy = (s[i] / w - s[j] / w).toFloat()
            val d = dx * dx + dy * dy
            if (d > best) { best = d; a = s[i]; b = s[j] }
        }
        return intArrayOf(a, b)
    }
}
