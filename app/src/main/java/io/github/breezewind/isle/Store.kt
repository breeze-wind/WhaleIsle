package io.github.breezewind.isle

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal object JournalJson {
    fun encode(b:Journal):String {
        val pages=JSONArray()
        b.pages.forEach { pages.put(JSONObject().put("p", it.page.name).put("t",it.at)) }
        val lines=JSONArray()
        b.history.takeLast(80).forEach { lines.put(JSONObject().put("id",it.id).put("text",it.text)
            .put("from",it.from.name).put("pending",it.pending).put("excluded",it.excluded)) }
        return JSONObject().put("started",b.started).put("whale",b.whale).put("callMe",b.callMe)
            .put("visits",b.visits).put("last",b.lastSeen).put("strokes",b.strokes)
            .put("pages",pages).put("quiet",b.quietUntil).put("nap",b.napUntil)
            .put("minutes",b.quietMinutes).put("still",b.still).put("pin",b.pinned)
            .put("messages",lines).put("draft",b.draft).put("hinted",b.hinted).put("cup",b.cup?.name).toString()
    }
    fun decode(data:String,now:Long):Journal {
        val j=JSONObject(data)
        val pages=j.optJSONArray("pages")?:JSONArray()
        val lines=j.optJSONArray("messages")?:JSONArray()
        return Journal(
            j.optLong("started",now),j.optString("whale"),j.optString("callMe"),
            j.optLong("last",now),j.optInt("visits",1),j.optInt("strokes"),
            (0 until pages.length()).mapNotNull { i->
                val n=pages.optJSONObject(i) ?:return@mapNotNull null
                Page.entries.find {it.name==n.optString("p")}?.let{Note(it,n.optLong("t"))}
            }.distinctBy {it.page}, j.optLong("quiet"),j.optLong("nap"),j.optInt("minutes"),
            j.optBoolean("still"),j.optString("pin"),
            (0 until lines.length()).mapNotNull { i->
                val n=lines.optJSONObject(i) ?:return@mapNotNull null
                From.entries.find {it.name==n.optString("from")}?.let {
                    Line(n.optLong("id"),n.optString("text"),it,n.optBoolean("pending"),n.optBoolean("excluded"))
                }
            },j.optString("draft"),j.optBoolean("hinted"), Cup.entries.find { it.name==j.optString("cup") }
        )
    }

    fun recover(book: Journal): Journal {
        if (book.history.none { it.pending }) return book
        val stopped = book.history.map { if (it.pending) it.copy(pending=false,excluded=true) else it }
        val info=Line((stopped.maxOfOrNull { it.id } ?: 0)+1, "上次对话中断。为避免重复发送，已暂停。点你发的气泡可取回原文。",From.NOTICE)
        return book.copy(history=(stopped+info).takeLast(80))
    }
}

internal class Store(context:Context, sandbox: Boolean = false){
    private val data=context.getSharedPreferences(if (sandbox) "test-room-v1" else "room-v1",Context.MODE_PRIVATE)
    fun load(now:Long): Journal {
        val raw=data.getString("journal",null)?:return Journal(now)
        return runCatching { JournalJson.recover(JournalJson.decode(raw,now)) }.getOrElse {
            data.edit { putString("recovery",raw) }
            Journal(now)
        }
    }
    fun discardRecovery(){ data.edit { remove("recovery") } }
    fun save(book:Journal){ data.edit { putString("journal",JournalJson.encode(book)) } }
    fun enabled()=data.getBoolean("online",false) && data.contains("credential")
    fun configured()=data.contains("credential")
    fun enable(yes:Boolean){data.edit { putBoolean("online",yes) }}
    fun clear(){
        data.edit { remove("credential").remove("iv").remove("online") }
        runCatching { KeyStore.getInstance("AndroidKeyStore").apply{load(null)}.deleteEntry(alias) }
    }
    private val alias=if (sandbox) "WhaleIsle.UiTest.v1" else "WhaleIsle.Companion.v1"
    private fun secret(): SecretKey {
        val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        (ks.getKey(alias,null) as? SecretKey)?.let {return it}
        val spec=KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore")
            .apply{init(spec)}.generateKey()
    }
    fun setKey(raw:String){
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE,secret())
        val sealed=c.doFinal(raw.trim().toByteArray())
        data.edit {
            putString("credential",Base64.encodeToString(sealed,Base64.NO_WRAP))
            putString("iv",Base64.encodeToString(c.iv,Base64.NO_WRAP))
            putBoolean("online",true)
        }
    }
    fun key():String {
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE,secret(),GCMParameterSpec(128,Base64.decode(data.getString("iv",""),Base64.NO_WRAP)))
        return String(c.doFinal(Base64.decode(data.getString("credential",""),Base64.NO_WRAP)),Charsets.UTF_8)
    }
}
