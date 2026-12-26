package io.github.breezewind.isle

import java.time.Instant
import java.time.ZoneId

enum class Pose(val label: String) {
    HERE("等你说话"), DRAW("在画鲸鱼"), SEA("在看海"), NAP("睡着了"), SMILE("在偷笑")
}

enum class SceneAction { HAIR, WAKE, DESK, WINDOW, LAMP, REST, BREAK, HELLO, IDLE }
enum class Page(val title: String, val hint: String) {
    WHALE("新来的鲸", "我画了条鲸。名字这一栏，留给你。"),
    LIGHT("海上的路灯", "原来那盏灯没在岸上，在一条小船的鼻尖。"),
    MOON("借来的月亮", "趁海面还平，把月亮捞进了画里。"),
    PAIR("同一张桌子", "你忙你的，我画我的。两个人的安静刚刚好。")
}

data class Note(val page: Page, val at: Long)
enum class From { ME, ROOM, MODEL, NOTICE }
enum class Cup(val label: String) {
    BLUE("蓝"), ORANGE("橘")
}
data class Line(val id: Long, val text: String, val from: From, val pending: Boolean = false, val excluded: Boolean = false)
data class Journal(
    val started: Long,
    val whale: String = "",
    val callMe: String = "",
    val lastSeen: Long = started,
    val visits: Int = 1,
    val strokes: Int = 0,
    val pages: List<Note> = emptyList(),
    val quietUntil: Long = 0L,
    val napUntil: Long = 0L,
    val quietMinutes: Int = 0,
    val still: Boolean = false,
    val pinned: String = "",
    val history: List<Line> = emptyList(),
    val draft: String = "",
    val hinted: Boolean = false,
    val cup: Cup? = null
) {
    val subject get() = whale.ifEmpty { "小鲸鱼" }
    val name get() = callMe.ifEmpty { "你" }
    fun keeps(page: Page) = pages.any { it.page == page }
    fun add(page: Page, now: Long) = if (keeps(page)) this else copy(pages = pages + Note(page,now))
    fun days(now: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        fun day(at: Long) = Instant.ofEpochMilli(at).atZone(zone).toLocalDate().toEpochDay()
        return (day(now)-day(started)).coerceAtLeast(0) + 1
    }
}

data class Room(
    val book: Journal,
    val pose: Pose = Pose.HERE,
    val caption: String = "",
    val next: Long = Long.MAX_VALUE,
    val returnPose: Pose = Pose.HERE,
    val lastPet: Long = 0L,
    val rapid: Int = 0,
    val step: Int = 0
) {
    val quiet get() = book.quietUntil > 0
    val asleep get() = book.napUntil > 0
    fun startQuiet(minutes: Int, now: Long): Room {
        require(minutes in 1..120)
        return copy(book = book.copy(quietUntil=now+minutes*60_000L, napUntil=0L,
            quietMinutes=minutes, hinted=true), pose=Pose.DRAW, next=Long.MAX_VALUE,
            caption=when (book.cup) {
                Cup.BLUE -> "你那只蓝杯子搁左边啦。今天也各忙各的。"
                Cup.ORANGE -> "橘杯给你。我把铅笔往这边挪挪。"
                null -> "画笔借我。等你忙完再看，不许偷瞄。"
            }, rapid=0)
    }
    fun chooseCup(value: Cup, now: Long): Room {
        if (!book.keeps(Page.PAIR)) return this
        val text = when {
            value == book.cup -> "记得呀，${value.label}色那只归你。"
            book.cup != null -> "成交，咱俩换。以后${value.label}色这只就是你的。"
            value == Cup.BLUE -> "好吧，蓝的给你。那我就霸占这只小橘子了。"
            else -> "橘色归你，蓝色归我。我就知道你会选那只。"
        }
        return copy(book=book.copy(cup=value),caption=text,
            next=if(quiet || asleep) next else now+55_000)
    }
    fun rename(whale: String, now: Long): Room {
        val clean = cleanName(whale)
        if(clean.isBlank()) return this
        val text = when(book.whale) {
            "" -> "好啊，叫「$clean」。我把它写在画的右下角了。"
            clean -> "「$clean」，这次我可没记错。"
            else -> "原来的名字我擦掉了。以后叫「$clean」。"
        }
        return copy(book=book.copy(whale=clean, hinted=true).add(Page.WHALE,now),
            caption=text, pose=if(quiet || asleep) pose else Pose.HERE, next=if(quiet || asleep) next else now+55_000)
    }

    // No simulated catch-up or fabricated activity while the app is closed.
    fun tick(now: Long, hour: Int): Room = when {
        quiet && now >= book.quietUntil -> copy(
            book=book.copy(quietUntil=0L, quietMinutes=0).add(Page.PAIR,now),
            pose=Pose.HERE, next=now+55_000,
            caption=if(!book.keeps(Page.PAIR)) "到点啦。画本里多了一张，猜猜哪只杯子是你的？"
                else "我画完了。你那边呢？先伸个懒腰。")
        asleep && now >= book.napUntil -> copy(
            book=book.copy(napUntil=0), pose=Pose.HERE, caption="唔……手臂压麻了。", next=now+50_000)
        now < next || quiet || asleep -> this
        pose==Pose.SMILE -> copy(pose=returnPose, next=now+50_000)
        else -> act(SceneAction.IDLE,now,hour)
    }

    fun act(action: SceneAction, now: Long, hour: Int = 12): Room {
        val b = book.copy(hinted=book.hinted || action!=SceneAction.IDLE)
        if(quiet && action!=SceneAction.BREAK) {
            return copy(caption="嘘。我们说好一起安静一会儿的。")
        }
        if(asleep && action !in listOf(SceneAction.WAKE,SceneAction.BREAK)) {
            return copy(caption="她翻了个身，又睡着了。")
        }
        val base=copy(book=b, rapid=0,step=step+1, next=now+55_000)
        return when(action) {
            SceneAction.BREAK -> if(quiet) base.copy(book=b.copy(quietUntil=0,quietMinutes=0),
                pose=Pose.HERE,caption="那就先停笔，过来歇会儿。") else base.copy(
                book=b.copy(napUntil=0), pose=Pose.HERE,caption="我醒了，窗子还开着吗？")
            SceneAction.HAIR -> {
                val times=if(lastPet>0L && now-lastPet in 0L..4_000L) rapid+1 else 1
                val lines=listOf("哎，我刚梳好的……算了，再来一下。","你手好暖。往左一点，对。","摸一下可以，别把我的小鲸鱼发夹碰掉。","嗯？这次换我摸摸你。")
                val text=when {
                    times==2 -> "还真再来一下啊。"
                    times==3 -> "停停停，要被你揉成海胆了。"
                    times>3 -> "让我缓口气，头发都翘起来了。"
                    else -> lines[b.strokes % lines.size]
                }
                base.copy(book=b.copy(strokes=b.strokes+1), lastPet=now, rapid=times, pose=Pose.SMILE,
                    returnPose=if(pose==Pose.SMILE) returnPose else pose, caption=text, next=now+3_600)
            }
            SceneAction.DESK -> base.copy(book=b.add(Page.WHALE,now),pose=Pose.DRAW,
                caption=if(b.whale.isBlank()) "还差一个名字。你想给它起什么？" else "我把「${b.subject}」的尾巴画翘了一点。")
            SceneAction.WINDOW -> base.copy(book=b.add(Page.LIGHT,now),pose=Pose.SEA,
                caption=if(!b.keeps(Page.LIGHT)) "看右边，那盏灯怎么在动？我得把它画下来。" else
                    if(b.whale.isNotBlank()) "你看那条尾巴，像不像「${b.whale}」？" else "那条鲸又钻下去了。咱们等它换口气。")
            SceneAction.LAMP, SceneAction.REST -> base.copy(
                book=b.copy(napUntil=now+20*60_000L).add(Page.MOON,now),
                pose=Pose.NAP,next=Long.MAX_VALUE,caption="借我二十分钟。要是有事，就叫醒我。")
            SceneAction.WAKE -> base.copy(book=b.copy(napUntil=0),pose=Pose.HERE,
                caption=if(asleep) "啊，没睡。我只是替画本挡一下光。" else "我还醒着呢。")
            SceneAction.HELLO -> base.copy(pose=Pose.HERE,caption=when(pose) {
                Pose.DRAW -> "我把铅笔放下了。你说。"
                Pose.SEA -> "我在数浪花，结果你一来，数到几忘了。"
                else -> if(step%2==0) "我听着呢。" else "凑这么近，想说悄悄话？"
            })
            SceneAction.IDLE -> {
                val to = when {
                    hour in 0..5 && pose!=Pose.NAP && step%3 == 1 -> Pose.NAP
                    pose==Pose.HERE -> if((step+hour)%2==0) Pose.SEA else Pose.DRAW
                    pose==Pose.SEA -> Pose.DRAW
                    else -> Pose.SEA
                }
                if(to==Pose.NAP) act(SceneAction.REST,now,hour)
                else base.copy(pose=to, next=now+65_000, caption=when {
                    to==Pose.DRAW && b.whale.isNotBlank() -> "再给「${b.subject}」添两道水花。"
                    to==Pose.DRAW -> "这一笔慢点，别把鲸画成了茄子。"
                    step%3==0 -> "今天想数到第三朵浪花就收工。"
                    else -> "我想看一会儿海。你坐这儿。"
                })
            }
        }
    }

    companion object {
        fun cleanName(value: String) = value.filter { it.isLetterOrDigit() || it=='·' }.take(12)
        fun enter(old: Journal, now: Long): Room {
            val b=old.copy(lastSeen=now, visits=old.visits + if(now-old.lastSeen>60_000) 1 else 0)
            val welcome=when {
                b.quietUntil>0 -> "我还在画，你忙你的。"
                b.napUntil>0 -> "她抱着袖子，睡得正香。"
                b.cup != null && b.visits % 2 == 0 -> "你那只${b.cup.label}杯子还在老地方。来，坐我旁边。"
                b.whale.isNotEmpty() -> "${b.callMe.ifBlank { "你" }}回来啦。来看看「${b.whale}」这条尾巴。"
                b.callMe.isNotEmpty() -> "${b.callMe}，坐这儿。给你留了半张桌子。"
                b.strokes>0 -> "发夹戴稳了。今天可以摸两下。"
                else -> "来得正好。这条鲸还没有名字，\n要不要一起想一个？"
            }
            return Room(b,pose=when {b.quietUntil>0 -> Pose.DRAW; b.napUntil>0 -> Pose.NAP; else -> Pose.HERE},
                caption=welcome,next=now+42_000).tick(now,12)
        }
    }
}
