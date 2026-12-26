package io.github.breezewind.isle

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class RoomTest {
    private val now = Instant.parse("2026-03-22T15:59:50Z").toEpochMilli()
    private val initial = Room.enter(Journal(now),now)

    @Test fun firstMeetingDoesNotInventAMemory() {
        assertEquals(Pose.HERE,initial.pose)
        assertTrue(initial.book.pages.isEmpty())
        assertTrue(initial.caption.contains("没有名字"))
        assertEquals(1, initial.book.visits)
    }
    @Test fun tapsHaveDifferentReactionsAndReturnToDrawing() {
        val draw = initial.act(SceneAction.DESK,now)
        val a = draw.act(SceneAction.HAIR,now+100)
        val b = a.act(SceneAction.HAIR,now+200)
        val c = b.act(SceneAction.HAIR,now+300)
        assertEquals(3, setOf(a.caption,b.caption,c.caption).size)
        assertEquals(3,c.book.strokes)
        assertEquals(Pose.SMILE,c.tick(now+3800,12).pose)
        assertEquals(Pose.DRAW,c.tick(now+3900,12).pose)
        assertEquals(1,c.act(SceneAction.HAIR,now+4500).rapid)
    }
    @Test fun newActionSupersedesSmilingTimer() {
        val r = initial.act(SceneAction.HAIR,now).act(SceneAction.WINDOW,now+100)
        assertEquals(Pose.SEA,r.tick(now+4000,9).pose)
    }
    @Test fun idleActivityIsBoundedAndLocal() {
        val r = initial.tick(now+42000,16)
        assertEquals(Pose.SEA,r.pose)
        assertEquals(Pose.DRAW,r.tick(now+109000,16).pose)
        assertEquals(initial.book,r.book)
        assertSame(initial,initial.tick(now+41999,16))
    }
    @Test fun nightRestAndManualWake() {
        val r = initial.copy(step=1).tick(now+42000,2)
        assertEquals(Pose.NAP,r.pose)
        assertTrue(r.asleep)
        assertTrue(r.book.keeps(Page.MOON))
        val awake = r.act(SceneAction.WAKE,now+43000)
        assertFalse(awake.asleep)
        assertEquals(Pose.HERE,awake.pose)
    }
    @Test fun napReallyEndsAfterTwentyMinutes() {
        val sleep = initial.act(SceneAction.LAMP,now)
        assertTrue(sleep.tick(now+1199999,3).asleep)
        assertFalse(Room.enter(sleep.book,now+1200000).asleep)
        assertEquals(Pose.NAP,sleep.act(SceneAction.WINDOW,now+100).pose)
    }
    @Test fun focusIsQuietAcrossRelaunchAndUnlocksOnce() {
        val r = initial.startQuiet(25,now)
        val resumed = Room.enter(r.book,now+14*60000)
        assertTrue(resumed.quiet)
        assertEquals(Pose.DRAW,resumed.pose)
        val waiting = resumed.act(SceneAction.HAIR,now+15*60000)
        assertEquals(0,waiting.book.strokes)
        assertFalse(waiting.tick(now+1499999,15).book.keeps(Page.PAIR))
        val done = Room.enter(waiting.book,now+1500000)
        assertEquals(Pose.HERE,done.pose)
        assertTrue(done.book.keeps(Page.PAIR))
        assertFalse(done.quiet)
        val again = done.startQuiet(1,now+2000000).tick(now+2060000,16)
        assertEquals(1,again.book.pages.size)
    }
    @Test fun stopEarlyLeavesPageBlank() {
        val r = initial.startQuiet(1,now).act(SceneAction.BREAK,now+59000)
        assertFalse(r.quiet)
        assertFalse(r.tick(now+61000,20).book.keeps(Page.PAIR))
    }
    @Test(expected=IllegalArgumentException::class) fun noNegativeTimer() {
        initial.startQuiet(-1,now)
    }
    @Test fun fourPagesCanBeEarnedInAnyOrder() {
        val r = initial.act(SceneAction.REST,now).act(SceneAction.WAKE,now)
            .act(SceneAction.WINDOW,now).act(SceneAction.WINDOW,now)
            .rename("阿鲸",now).startQuiet(1,now).tick(now+60000,14)
        assertEquals(listOf(Page.MOON,Page.LIGHT,Page.WHALE,Page.PAIR),r.book.pages.map{it.page})
        assertTrue(Room.enter(r.book,now+64000).caption.contains("阿鲸"))
    }
    @Test fun namesAreBoundedAndEmptyRenameDoesNotErase() {
        val r = initial.rename(" 月 光 · 12! ",now)
        assertEquals("月光·12",r.book.whale)
        assertSame(r,r.rename("！",now))
        assertEquals(12,r.rename("蓝".repeat(30),now).book.whale.length)
        assertEquals(1,r.rename("水星",now).book.pages.size)
    }
    @Test fun datesUseLocalMidnightAndNeverGoNegative() {
        val zone = ZoneId.of("Asia/Shanghai")
        assertEquals(1L,initial.book.days(now-88000000,zone))
        assertEquals(2L,initial.book.days(now+10000,zone))
        assertEquals(1L,initial.book.days(now+10000,ZoneId.of("UTC")))
    }
    @Test fun clockIsRoundedUp() {
        assertEquals("01:00",timeLeft(now+59999,now))
        assertEquals("00:01",timeLeft(now+1,now))
        assertEquals("00:00",timeLeft(now-100,now))
    }
}
