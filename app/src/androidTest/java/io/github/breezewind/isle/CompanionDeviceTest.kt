package io.github.breezewind.isle

import android.app.Application
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

/** Never use the user's live journal, alias or a real model account. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class CompanionDeviceTest {
    @get:Rule val ui = createComposeRule()
    private val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
    private val disk = Store(app, sandbox = true)
    private lateinit var vm: CabinModel
    private val input get() = ui.onNode(hasSetTextAction())
    private fun text(label:String) = ui.onNodeWithText(label)
    private fun icon(label:String) = ui.onNodeWithContentDescription(label)

    @Before fun fresh() {
        ui.runOnIdle {
            disk.clear()
            disk.save(Journal(System.currentTimeMillis(), still=true))
            vm=CabinModel(app,disk)
        }
        ui.setContent { Cabin(vm,mini=false,visible=false,pin={}) }
    }
    @After fun clean() {
        ui.runOnIdle {
            vm.cancel()
            vm.persist()
            disk.clear()
            disk.save(Journal(1))
        }
    }
    @Test fun petWindowAndDeskAreDistinctAndAccessible() {
        icon("碰碰她的头发").performClick()
        ui.runOnIdle { assertEquals(Pose.SMILE,vm.room.pose) }
        icon("一起看窗外的海").performClick()
        ui.runOnIdle { assertEquals(Pose.SEA,vm.room.pose) }
        icon("桌上的画本").performClick()
        text("窗边画本").assertExists()
        input.performTextInput("小满")
        text("写在画上").performScrollTo().performClick()
        ui.runOnIdle {
            assertEquals("小满",vm.room.book.whale)
            assertTrue(vm.room.book.keeps(Page.LIGHT))
            assertEquals("小满",CabinModel(app,disk).room.book.whale)
        }
    }
    @Test fun tapSendClearsDraftAndHardwareEnterSends() {
        text("聊一聊").performClick()
        input.performTextInput("在干嘛")
        icon("发送").performClick()
        ui.runOnIdle { assertEquals("",vm.draft) }
        input.performTextInput("我好累")
        input.performKeyInput { pressKey(Key.Enter) }
        ui.waitUntil(5500) { !vm.sending }
        ui.runOnIdle {
            assertTrue(vm.draft.isEmpty())
            val lines=vm.room.book.history
            assertEquals(listOf("在干嘛","我好累"),lines.filter{it.from==From.ME}.map{it.text})
            assertEquals(3,lines.count{it.from==From.ROOM})
            assertTrue(lines.last().text.contains("靠一会"))
        }
    }
    @Test fun burstRepliesUseOrderedContextAndKeepTheNewDraft() {
        ui.runOnIdle {
            listOf("鲸鱼叫小满吧","叫我小风","鲸鱼叫什么","我是谁","一起看海","在干嘛").forEach {
                vm.edit(it)
                assertTrue(vm.enqueue())
                assertEquals("",vm.draft)
            }
            assertEquals(6,vm.room.book.history.count{it.pending})
            vm.edit("这一句还没发完")
        }
        ui.waitUntil(7000) { !vm.sending }
        ui.runOnIdle {
            val lines=vm.room.book.history
            assertEquals(13,lines.size)
            assertEquals(13,lines.map{it.id}.distinct().size)
            assertFalse(lines.any{it.pending})
            assertTrue(lines[6].text.contains("小满"))
            assertTrue(lines[8].text.contains("小风"))
            assertTrue(lines[12].text.contains("窗外"))
            assertEquals("这一句还没发完",CabinModel(app,disk).draft)
        }
    }
    @Test fun queueLimitKeepsThirteenthAndCancellationNeverResends() {
        ui.runOnIdle {
            repeat(12) { vm.edit("第 $it 条"); assertTrue(vm.enqueue()) }
            vm.edit("多余一条")
            assertFalse(vm.enqueue())
            assertEquals("多余一条",vm.draft)
            vm.cancel()
            assertFalse(vm.sending)
            assertFalse(vm.room.book.history.any{it.pending})
            assertEquals(From.NOTICE,vm.room.book.history.last().from)
            val restored=CabinModel(app,disk)
            assertFalse(restored.sending)
            assertEquals("多余一条",restored.draft)
        }
    }
    @Test fun stopEarlyThenFinishOneMinuteAndChooseCup() {
        text("陪我").performClick()
        text("1").performClick()
        text("一起专心 1 分钟").performScrollTo().performClick()
        text("结束专注").performClick()
        ui.runOnIdle {
            assertFalse(vm.room.book.keeps(Page.PAIR))
            vm.quiet(1)
            val deadline=vm.room.book.quietUntil
            vm.tick(deadline-1,true)
            assertTrue(vm.room.quiet)
            vm.tick(deadline,true)
            assertTrue(vm.room.book.keeps(Page.PAIR))
        }
        text("画本").performClick()
        icon("第 4 页").performClick()
        ui.onNodeWithText("要蓝色的",substring=true).performScrollTo().performClick()
        ui.runOnIdle { assertEquals(Cup.BLUE,CabinModel(app,disk).room.book.cup) }
    }
    @Test fun preferencesSaveAndOptInNeedsAKey() {
        icon("偏好设置").performClick()
        ui.onAllNodes(hasSetTextAction())[0].performTextInput("小风")
        ui.onAllNodes(hasSetTextAction())[1].performTextInput("喜欢橘子")
        text("保存设置").performScrollTo().performClick()
        ui.runOnIdle {
            val next=CabinModel(app,disk)
            assertEquals("小风",next.room.book.callMe)
            assertEquals("喜欢橘子",next.room.book.pinned)
            assertFalse(next.online)
            assertFalse(next.setOnline(true,""))
        }
    }
    @Test fun androidKeystoreRoundTripWithDummyValueAndNoNetwork() {
        ui.runOnIdle {
            assertTrue(vm.setOnline(true,"instrumentation-not-a-real-token"))
            assertEquals("instrumentation-not-a-real-token",disk.key())
            assertFalse(JournalJson.encode(vm.room.book).contains("instrumentation-"))
            assertTrue(CabinModel(app,disk).online)
            assertTrue(vm.setOnline(false,""))
            assertTrue(vm.hasKey)
            assertFalse(vm.online)
            vm.unlink()
            assertFalse(disk.configured())
        }
    }
    @Test fun savedDraftDoesNotBecomeAnUnpromptedMessage() {
        ui.runOnIdle {
            vm.edit("明天再讲")
            vm.persist()
            val next=CabinModel(app,disk)
            assertEquals("明天再讲",next.draft)
            assertFalse(next.sending)
            assertTrue(next.room.book.history.isEmpty())
            next.clearHistory()
            assertEquals("",CabinModel(app,disk).draft)
        }
    }
}
