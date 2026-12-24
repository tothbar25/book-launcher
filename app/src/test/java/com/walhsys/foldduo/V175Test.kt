package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Test
class V175Test {
    @Test fun capsuleOverridesThemeTransparencyEveryScheme() {
        for (id in listOf("duo","glassdark","glasslight","glass",
                "light","blue","darker","amoled","materialyou")) {
            assertEquals(id, 1f, duoTheme(id).islandBg.alpha, 0f)
            assertEquals(id, 1f, capsuleShellColor(duoTheme(id)).alpha, 0f)
        }
    }
    @Test fun userSettingsCannotRetranslucentCapsule() {
        for (dark in listOf(0f, 0.3f, 0.6f))
            for (tint in listOf(-1f, 0f, 1f)) {
                val t = duoTheme("duo", elementDarkness = dark,
                    backgroundTint = tint)
                assertEquals(1f, t.islandBg.alpha, 0f)
                assertEquals(1f, capsuleShellColor(t).alpha, 0f)
            }
    }
}
