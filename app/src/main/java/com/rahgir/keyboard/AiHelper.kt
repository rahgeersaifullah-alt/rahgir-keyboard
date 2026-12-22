package com.rahgir.keyboard

import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

// اختیاری AI مدد: صرف اسی وقت چلتی ہے جب صارف نے اجازت دی ہو اور بٹن دبائے۔
object AiHelper {
    private val ui = Handler(Looper.getMainLooper())

    fun run(key: String, instruction: String, text: String, cb: (String?, String?) -> Unit) {
        Thread {
            var res: String? = null
            var err: String? = null
            try {
                val body = JSONObject()
                    .put("model", "claude-haiku-5-5")
                    .put("max_tokens", 1000)
                    .put("system", "You are a writing assistant inside a keyboard for Urdu, Saraiki and English users. " +
                        "Follow the instruction and reply with ONLY the resulting text: no explanations, no quotes. " +
                        "Keep the language and script of the input unless told to translate. Instruction: " + instruction)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", text)))
                val c = URL("https://api.anthropic.com/v1/messages").openConnection() as HttpURLConnection
                c.requestMethod = "POST"; c.connectTimeout = 15000; c.readTimeout = 40000; c.doOutput = true
                c.setRequestProperty("content-type", "application/json")
                c.setRequestProperty("x-api-key", key)
                c.setRequestProperty("anthropic-version", "2023-06-01")
                c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val code = c.responseCode
                val s = (if (code in 200..299) c.inputStream else c.errorStream).bufferedReader().use { it.readText() }
                if (code in 200..299) res = JSONObject(s).getJSONArray("content").getJSONObject(0).getString("text").trim()
                else err = if (code == 401) "API کلید درست نہیں" else "خرابی $code"
            } catch (e: Exception) {
                err = "انٹرنیٹ یا کلید کا مسئلہ"
            }
            ui.post { cb(res, err) }
        }.start()
    }
}
