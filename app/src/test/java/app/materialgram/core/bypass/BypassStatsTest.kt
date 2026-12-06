package app.materialgram.core.bypass

import org.junit.Test
import org.junit.Assert.assertEquals

class BypassStatsTest {
    @Test
    fun parsesNativeSummary() {
        val s = BypassManager.parseStats(
            "total=12 active=3 ws=5 tcp_fb=0 cf=1 front=0 bad=0 masked=0 err=0 pool=2/4 cf_pool=n/a up=1.5KB down=2.0MB",
        )
        assertEquals(3, s.activeConnections)
        assertEquals(12, s.totalConnections)
        assertEquals("1.5KB", s.up)
        assertEquals("2.0MB", s.down)
    }

    @Test
    fun garbageGivesDefaults() {
        assertEquals(BypassStats(), BypassManager.parseStats("nonsense"))
    }
}
