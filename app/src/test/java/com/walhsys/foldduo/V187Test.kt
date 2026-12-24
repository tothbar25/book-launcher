package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class V187Test {
    @Test fun draggedOrderStays() {
        val cats = listOf("Social","Media","Games","Shopping")
        val dragged = listOf("Media","Games","Social","Shopping")
        assertEquals(dragged, categoryDisplayOrder(dragged, cats))
        // Deleted category drops out, new one appends.
        assertEquals(listOf("Games","Social","Food & Drink"),
            categoryDisplayOrder(
                listOf("Games","Gone","Social"),
                listOf("Social","Games","Food & Drink")))
        assertEquals(cats, categoryDisplayOrder(emptyList(), cats))
    }
    @Test fun versionIs193() {
        assertTrue(CURRENT_VERSION_CODE >= 193)
    }
}
