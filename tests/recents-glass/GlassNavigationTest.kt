package com.android.dialer.expressive

/** Host-only navigation regression test; no Android runtime or test call placement. */
fun main() {
    val keys = listOf("recents", "speed_dial", "favorites", "contacts", "voicemail")
    var cases = 0
    // Test every combination, even though preferences allow hiding at most two pages.
    for (mask in 0 until (1 shl keys.size)) {
        val hidden = keys.indices.filter { mask and (1 shl it) != 0 }.toSet()
        val expected = keys.indices.toSet() - hidden
        for (hiddenRepresentation in listOf(hidden.map { keys[it] }.toSet(), hidden.map { it.toString() }.toSet())) {
            val visible = visibleGlassPages(hiddenRepresentation)
            check(visible == expected) { "Hidden page preference mismatch: $hiddenRepresentation" }
            val dock = listOf(0, 3).filter { it in visible }
            val overflow = glassOverflowPages(visible)
            check((dock + overflow).toSet() == visible) { "Page is unreachable" }
            check((dock + overflow).distinct().size == visible.size) { "Duplicate page route" }
            check(overflow == listOf(1, 2, 4).filter { it in expected })
            for (current in keys.indices) {
                val search = glassSearchPage(current, visible)
                val expectedSearch = if (current in listOf(0, 3, 2) && current in expected) current
                    else listOf(0, 3, 2).firstOrNull { it in expected }
                check(search == expectedSearch) { "Search routed incorrectly: $current, $hiddenRepresentation" }
                cases++
            }
        }
    }
    check(visibleGlassPages(setOf("recents", "3")) == setOf(1, 2, 4))
    println("PASS: $cases navigation/search permutations plus mixed hidden-page keys")
}
