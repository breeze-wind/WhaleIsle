package io.github.breezewind.isle

import android.app.Application
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import java.time.LocalTime

internal class CabinModel(app:Application, private val disk:Store): AndroidViewModel(app) {
    constructor(app:Application):this(app,Store(app))
    private val api=Connection()
    private fun time()=System.currentTimeMillis()
    var room by mutableStateOf(Room.enter(disk.load(time()),time()))
        private set
    var online by mutableStateOf(disk.enabled())
        private set
    var hasKey by mutableStateOf(disk.configured())
        private set
    var draft by mutableStateOf(room.book.draft)
        private set
    var sending by mutableStateOf(false)
        private set
    var lastError by mutableStateOf("")
        private set
    private var seq=room.book.history.maxOfOrNull {it.id}?:0L
    private var job:Job?=null
    private var pendingDraft:Job?=null
    private var generation=0
    private val book get()=room.book

    init {disk.save(book)}
    private fun update(r:Room) {
        val new=r.copy(book=r.book.copy(draft=draft))
        val changed=book!=new.book
        room=new
        if(changed) disk.save(book)
    }
    fun persist() {
        pendingDraft?.cancel()
        update(room.copy(book=book.copy(lastSeen=time())))
    }
    fun edit(value:String){
        lastError=""
        draft=value.take(1000)
        pendingDraft?.cancel()
        pendingDraft=viewModelScope.launch { delay(350); update(room) }
    }
    fun tick(now:Long,free:Boolean){
        if(free || room.quiet || room.asleep || room.pose==Pose.SMILE) {
            val next=room.tick(now, LocalTime.now().hour)
            if(next!=room) update(next)
        }
    }
    fun doAction(action:SceneAction) = update(room.act(action,time()))
    fun quiet(minutes:Int) = update(room.startQuiet(minutes,time()))
    fun chooseCup(cup: Cup) = update(room.chooseCup(cup,time()))
    fun rename(value: String) = update(room.rename(value,time()))
    fun setProfile(name: String,pin:String,still:Boolean){
        update(room.copy(book=book.copy(callMe=Room.cleanName(name),pinned=pin.trim().take(200),still=still)))
    }
    fun setOnline(wanted:Boolean,key:String):Boolean {
        if(sending) return false
        if(wanted && key.isBlank() && !hasKey) return false
        return runCatching {
            if(wanted && key.isNotBlank()) disk.setKey(key)
            disk.enable(wanted)
            online=disk.enabled()
            hasKey=disk.configured()
            true
        }.getOrDefault(false)
    }
    fun unlink(){
        cancel()
        disk.clear()
        online=false
        hasKey=false
    }
    fun clearHistory(){
        cancel()
        disk.discardRecovery()
        draft=""
        update(room.copy(book=book.copy(history=emptyList()),caption="好，从这句重新聊。"))
    }
    fun reset(){
        unlink()
        disk.discardRecovery()
        draft=""
        update(Room.enter(Journal(time()),time()))
    }
    fun cancel(){
        lastError=""
        generation++
        job?.cancel()
        api.cancel()
        sending=false
        if(book.history.any {it.pending}){
            val interrupted=JournalJson.recover(book)
            seq=maxOf(seq,interrupted.history.last().id)
            update(room.copy(book=interrupted,caption="先停一下，原文还在。"))
        }
    }
    fun enqueue():Boolean {
        val text=draft.trim()
        if(text.isEmpty()) return false
        if(book.history.count{it.pending}>=12) {
            lastError="还有 12 条没回，先替你留在输入框里。"
            return false
        }
        lastError=""
        draft=""
        val history = if (book.history.isEmpty() && room.caption.isNotBlank())
            listOf(Line(++seq,room.caption,From.ROOM)) else book.history
        val new=(history+Line(++seq,text,From.ME,true)).takeLast(80)
        update(room.copy(book=book.copy(history=new)))
        if(!sending){
            sending=true
            val current=generation
            job=viewModelScope.launch { drain(current) }
        }
        return true
    }
    private suspend fun drain(current:Int){
        try {
            while(current==generation) {
                val first=book.history.firstOrNull {it.pending}?:break
                val snapshot=room
                val local=Dialogue.local(snapshot,first.text,time())
                val cloud=online && !local.localAction
                var from=if(cloud) From.MODEL else From.ROOM
                var localNow=local
                val text=try {
                    if(cloud) withContext(Dispatchers.IO) {
                        val key=try { disk.key() } catch(e:Exception) {
                            throw ServiceFailure("无法读取密钥。请重新设置。")
                        }
                        ensureActive()
                        api.reply(key,snapshot,first.text)
                    } else {
                        delay(280)
                        localNow=Dialogue.local(room,first.text,time())
                        localNow.text
                    }
                } catch(e:CancellationException) { throw e }
                catch(e:Exception){
                    from=From.NOTICE
                    val note=when (e){
                        is ServiceFailure-> e.explanation
                        is java.io.InterruptedIOException -> "等太久了，没有重发。"
                        else -> "没有收到回复。请检查网络或密钥。"
                    }
                    "$note 点自己的气泡可以取回原文。"
                }
                if(generation!=current) return
                val final=when {
                    from==From.NOTICE -> room
                    cloud -> room.copy(caption=text,next=if(room.quiet || room.asleep) Long.MAX_VALUE else time()+58_000)
                    else -> localNow.room
                }
                val reply=Line(++seq,text,from)
                val messages=book.history.flatMap { line ->
                    if(line.id==first.id) listOf(line.copy(pending=false,excluded=from==From.NOTICE),reply) else listOf(line)
                }.takeLast(80)
                update(final.copy(book=final.book.copy(history=messages)))
                if(from==From.NOTICE){
                    if(messages.any{it.pending}){
                        val paused=JournalJson.recover(book)
                        seq=maxOf(seq,paused.history.last().id)
                        update(room.copy(book=paused))
                    }
                    return
                }
            }
        } finally { if(generation==current) sending=false }
    }
    override fun onCleared() { api.cancel() }
}
