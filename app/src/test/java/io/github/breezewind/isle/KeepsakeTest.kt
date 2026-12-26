package io.github.breezewind.isle

import org.junit.Assert.*
import org.junit.Test

class KeepsakeTest {
    private val r=Room.enter(Journal(10000),10000)
    private val pair=r.startQuiet(1,10000).tick(70000,9)

    @Test fun cupsOnlyAppearAfterSharingSomeQuiet() {
        assertNull(r.chooseCup(Cup.BLUE,20000).book.cup)
        assertNull(Dialogue.local(r,"我要蓝色的",20000).room.book.cup)
        assertTrue(pair.book.keeps(Page.PAIR))
    }
    @Test fun sheRemembersTheCupAndAcceptsASwap() {
        val picked=Dialogue.local(pair,"我要蓝色的",71000)
        assertTrue(picked.localAction)
        val b=JournalJson.decode(JournalJson.encode(picked.room.book),74000)
        val next=Room.enter(b,174000)
        assertEquals(Cup.BLUE,next.book.cup)
        assertTrue(Dialogue.local(next,"哪个杯子是我的",175000).text.contains("蓝杯子是你的"))
        val changed=Dialogue.local(next,"我选橘色",176000).room
        assertEquals(Cup.ORANGE,changed.book.cup)
        assertTrue(changed.startQuiet(5,177000).caption.contains("橘杯"))
        assertEquals(changed.book,changed.chooseCup(Cup.ORANGE,200000).book)
    }
    @Test fun consentedMemoryIsAvailableWithoutAChatServer() {
        val local=Room(r.book.copy(pinned="不喜欢下雨"))
        assertTrue(Dialogue.local(local,"你还记得什么",11000).text.contains("不喜欢下雨"))
    }
    @Test fun tallScreensKeepWindowAndBookWhereTheyArePainted() {
        val crop=ArtViewport(1080f,2340f)
        assertFalse(crop.lampVisible)
        assertTrue(crop.seaX in .87f.. .95f)
        assertEquals(.709f,crop.deskY,.001f)
        assertTrue(crop.hairX in .2f.. .4f)
    }
    @Test fun shortScreensShiftTheDeskAndKeepLightSwitch() {
        val crop=ArtViewport(790f,1000f)
        assertTrue(crop.lampVisible)
        assertTrue(crop.deskY in .82f.. .92f)
        assertTrue(crop.hairY < .22f)
    }
}
