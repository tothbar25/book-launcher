package com.walhsys.foldduo
import android.content.pm.ApplicationInfo
import org.junit.Assert.assertEquals
import org.junit.Test
class CategoryTest {
    @Test fun heuristics() {
        assertEquals("Social", Categories.categorise("com.whatsapp", ApplicationInfo.CATEGORY_UNDEFINED, false))
        assertEquals("Finance", Categories.categorise("com.revolut.revolut", ApplicationInfo.CATEGORY_UNDEFINED, false))
        assertEquals("Games", Categories.categorise("com.example.thing", ApplicationInfo.CATEGORY_GAME, false))
        assertEquals("System", Categories.categorise("com.samsung.android.foo", ApplicationInfo.CATEGORY_UNDEFINED, true))
        assertEquals("Other", Categories.categorise("org.example.unknown", ApplicationInfo.CATEGORY_UNDEFINED, false))
    }
    @Test fun v4ScreenshotFixes() {
        // Chrome/Edge declare CATEGORY_SOCIAL but are browsers -> Tools.
        assertEquals("Tools", Categories.categorise("com.android.chrome", ApplicationInfo.CATEGORY_SOCIAL, false, "Chrome"))
        assertEquals("Tools", Categories.categorise("com.microsoft.emmx", ApplicationInfo.CATEGORY_SOCIAL, false, "Edge"))
        // Argos/Amex declared productivity -> Shopping/Finance, not the dumping ground.
        assertEquals("Shopping", Categories.categorise("com.homeretailgroup.argos.android", ApplicationInfo.CATEGORY_PRODUCTIVITY, false, "Argos"))
        assertEquals("Finance", Categories.categorise("com.americanexpress.android.acctsvcs.uk", ApplicationInfo.CATEGORY_PRODUCTIVITY, false, "Amex UK"))
        assertEquals("Food & Drink", Categories.categorise("com.ubercab.eats", ApplicationInfo.CATEGORY_PRODUCTIVITY, false, "Uber Eats"))
        assertEquals("Travel", Categories.categorise("com.ubercab", ApplicationInfo.CATEGORY_MAPS, false, "Uber"))
        assertEquals("Shopping", Categories.categorise("com.amazon.mShop.android.shopping", ApplicationInfo.CATEGORY_PRODUCTIVITY, false, "Amazon Shopping"))
        assertEquals("Media", Categories.categorise("com.amazon.avod.thirdpartyclient", ApplicationInfo.CATEGORY_VIDEO, false, "Prime Video"))
    }
    @Test fun v63AuditFixes() {
        val u = ApplicationInfo.CATEGORY_UNDEFINED
        // Finance now beats Shopping for supermarket banks.
        assertEquals("Finance", Categories.categorise("com.tesco.bank", u, false, "Tesco Bank"))
        assertEquals("Finance", Categories.categorise("com.mandsbank", u, false, "M&S Bank"))
        assertEquals("Shopping", Categories.categorise("com.tesco.grocery", u, false, "Tesco"))
        // Substring traps removed.
        assertEquals("Productivity", Categories.categorise("com.example.biz", u, false, "Business Planner"))
        assertEquals("Other", Categories.categorise("org.example.switcher", u, false, "Switcher"))
        assertEquals("Other", Categories.categorise("org.example.pretty", u, false, "Pretty Things"))
        assertEquals("Travel", Categories.categorise("com.ringgo.parking", u, false, "RingGo"))
        assertEquals("Tools", Categories.categorise("com.ring.android", u, false, "Ring"))
        assertEquals("Media", Categories.categorise("com.adobe.psmobile", u, false, "Photoshop"))
        assertEquals("Social", Categories.categorise("com.meetup.android", u, false, "Meetup"))
        assertEquals("System", Categories.categorise("com.android.settings", u, true, "Settings"))
        assertEquals("Shopping", Categories.categorise("com.sec.android.app.samsungapps", u, true, "Galaxy Store"))
        // Expanded brand mapping.
        assertEquals("Finance", Categories.categorise("com.transferwise.android", u, false, "Wise"))
        assertEquals("Health", Categories.categorise("com.whoop.android", u, false, "WHOOP"))
        assertEquals("Food & Drink", Categories.categorise("com.doordash.driverapp", u, false, "DoorDash"))
        assertEquals("Travel", Categories.categorise("uk.co.stagecoach", u, false, "Stagecoach Bus"))
    }
}
