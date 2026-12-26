package io.github.breezewind.isle

import org.json.JSONObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

internal class Connection(private val url: String = "https://api.deepseek.com/chat/completions") {
    private val client = OkHttpClient.Builder().callTimeout(22,TimeUnit.SECONDS)
        .connectTimeout(8,TimeUnit.SECONDS).readTimeout(18,TimeUnit.SECONDS)
        .retryOnConnectionFailure(false).followRedirects(false).followSslRedirects(false).build()
    fun cancel()=client.dispatcher.cancelAll()
    fun reply(key:String,room:Room,message:String):String{
        val payload=JSONObject().put("model","deepseek-flash")
            .put("messages",Dialogue.prompt(room,message))
            .put("max_tokens",350).put("temperature",0.85)
            .put("thinking",JSONObject().put("type","disabled"))
            .put("stream",false)
        val request=Request.Builder().url(url).header("Authorization","Bearer $key")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())).build()
        return client.newCall(request).execute().use { r->
            if(!r.isSuccessful) throw ServiceFailure(when(r.code){
                401,403 -> "密钥不可用，请到设置检查。"
                402 -> "模型余额不足，已保留原文。"
                429 -> "请求太密了，稍后再试。"
                else -> "模型暂时没接通（${r.code}）。"
            })
            val raw=r.body?.source()?:throw ServiceFailure("没有收到内容。")
            if(raw.request(256*1024L)) throw ServiceFailure("回复过长。")
            val text=JSONObject(raw.readUtf8()).getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content").trim()
            if(text.isBlank() || text=="null") throw ServiceFailure("回复为空。")
            text.take(1600)
        }
    }
}
internal class ServiceFailure(val explanation:String):Exception()
