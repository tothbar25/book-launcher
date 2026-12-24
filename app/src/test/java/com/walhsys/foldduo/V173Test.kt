package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Test
class V173Test {
    @Test fun shellOpaque() {
        assertEquals(1f, CAPSULE_SHELL_DARK.alpha, 0f)
        assertEquals(1f, CAPSULE_SHELL_LIGHT.alpha, 0f)
    }
}
