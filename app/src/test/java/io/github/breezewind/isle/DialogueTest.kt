package io.github.breezewind.isle

import org.junit.Assert.*
import org.junit.Test

class DialogueTest {
    private val initial = Room.enter(Journal(10000),10000)
    private fun chat(text: String, r: Room = initial) = Dialogue.local(r,text,12345)

    @Test fun canNameWhaleFromOpener() {
        listOf("那叫小满吧", "鲸鱼叫小满吧","就叫小满","它叫小满","给这条鲸取名小满","小鲸鱼叫「小满」").forEach {
            val result = chat(it)
            assertTrue(it,result.localAction)
            assertEquals(it,"小满",result.room.book.whale)
        }
    }
    @Test fun renameCorrectsEarlierName() {
        val a = chat("鲸鱼叫小蓝吧").room
        val b = chat("不对，改叫小满",a).room
        assertEquals("小满",b.book.whale)
        assertTrue(chat("还记得那条鲸叫什么吗",b).text.contains("小满"))
        assertEquals(1,b.book.pages.size)
    }
    @Test fun namesOfYouHerAndWhaleAreDifferent() {
        val r = chat("以后叫我小风吧",initial.rename("阿夏",10500)).room
        assertEquals("小风",r.book.callMe)
        assertTrue(chat("我是谁",r).text.contains("小风"))
        assertTrue(chat("你叫什么名字",r).text.contains("大肥鱼"))
        assertTrue(chat("它叫什么名字",r).text.contains("阿夏"))
    }
    @Test fun questionCannotGiveWhaleAName() {
        listOf("你叫什么","叫什么好呢","鲸鱼叫啥","它叫什么名字","你叫我什么","叫醒你","你说叫什么").forEach {
            assertEquals(it,"",chat(it).room.book.whale)
        }
    }
    @Test fun respondsToCurrentActivity() {
        val sea = chat("一起看海").room
        val drawn = chat("画画").room
        assertTrue(chat("在干啥",sea).text.contains("窗外"))
        assertTrue(chat("现在呢",sea).text.contains("窗外"))
        assertTrue(chat("你在干嘛",drawn).text.contains("画"))
        assertTrue(chat("你在干嘛",chat("晚安").room).text.contains("打盹"))
        assertTrue(chat("你在干嘛",chat("摸摸头").room).text.contains("头发"))
    }
    @Test fun quietAndWakeCommandsAreLocal() {
        val r = chat("陪我学习")
        assertTrue(r.localAction)
        assertTrue(r.room.quiet)
        assertEquals(25,r.room.book.quietMinutes)
        assertFalse(chat("结束专注",r.room).room.quiet)
        val sleep = chat("晚安")
        assertTrue(sleep.room.asleep)
        assertFalse(chat("醒醒",sleep.room).room.asleep)
    }
    @Test fun avoidsImmediateRepetition() {
        val text = chat("我今天好累").text
        val next = initial.copy(book = initial.book.copy(history=listOf(Line(5,text,From.ROOM))))
        assertNotEquals(text,chat("我好累",next).text)
    }
    @Test fun promptHasOnlyCompletedMessages() {
        val history = (1L..32L).map { Line(it,"已完成-$it",if(it%2L==1L) From.ME else From.ROOM) } +
            listOf(Line(34,"当前",From.ME,true),Line(35,"下一条",From.ME,true),Line(36,"内部错误",From.NOTICE))
        val b = initial.book.copy(history = history,callMe = "小风",whale = "阿夏",draft = "草稿不能进上下文")
        val payload = Dialogue.prompt(Room(b,Pose.SEA),"当前")
        assertEquals(22,payload.length())
        assertEquals("已完成-13",payload.getJSONObject(1).getString("content"))
        assertEquals("当前",payload.getJSONObject(21).getString("content"))
        val system = payload.getJSONObject(0).getString("content")
        for (word in listOf("小风","在看海","阿夏")) assertTrue(system.contains(word))
        for (word in listOf("草稿不能进上下文","下一条","内部错误")) assertFalse(payload.toString().contains(word))
    }
    @Test fun storedJournalSurvivesRoundTrip() {
        val b = initial.rename("海风",12000).act(SceneAction.WINDOW,14000).startQuiet(15,15000).book
            .copy(callMe="岛主",still=true,strokes=4,draft="还没打完",pinned="下雨时会散步",
                history=listOf(Line(1,"你好",From.ME),Line(2,"你好呀",From.MODEL)))
        assertEquals(b,JournalJson.decode(JournalJson.encode(b),99999))
    }
    @Test fun interruptedChatIsRetainedAndNeverAutomaticallyRetried() {
        val b = initial.book.copy(history = listOf(Line(7,"在干嘛",From.ME,true),Line(8,"还有一条",From.ME,true)))
        val restored = JournalJson.recover(JournalJson.decode(JournalJson.encode(b),20000))
        assertFalse(restored.history.any { it.pending })
        assertEquals(From.NOTICE,restored.history.last().from)
        assertEquals(3,restored.history.size)
        val resumed=JournalJson.decode(JournalJson.encode(restored),21000)
        assertEquals(2,Dialogue.prompt(Room(resumed),"新的一条").length())
        assertEquals("在干嘛",restored.history.first().text)
        assertEquals(restored,JournalJson.recover(restored))
    }
    @Test fun unknownFuturePageOrSenderDoesNotEraseToday() {
        val b=JournalJson.decode("""{"whale":"岛","pages":[{"p":"TOMORROW"},{"p":"PAIR","t":123}],"messages":[{"from":"FUTURE"}]}""",100)
        assertEquals("岛",b.whale)
        assertEquals(listOf(Note(Page.PAIR,123)),b.pages)
        assertTrue(b.history.isEmpty())
    }
    @Test fun onlyRecentEightyMessagesPersist() {
        val b = initial.book.copy(history=(1L..120L).map { Line(it,"问候",From.ROOM) })
        val restored=JournalJson.decode(JournalJson.encode(b),88888)
        assertEquals(80,restored.history.size)
        assertEquals(41L,restored.history.first().id)
    }
}
