package com.opentune.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.opentune.BuildConfig
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.URL
import java.util.UUID
import javax.net.ssl.HttpsURLConnection

internal object Premium {
    val names = listOf("Original", "Glassmorphism", "Claymorphism", "Neubrutalism", "Retro OS", "Spatial UI")
    var paid by mutableStateOf(false)
    var choice by mutableIntStateOf(0)
    var offer by mutableStateOf(JSONObject())
    var error by mutableStateOf("")
    var busy by mutableStateOf(false)
    fun active() = paid
    fun style() = if (paid) choice else 0
    fun prefs(c: Context) = c.getSharedPreferences("toji", Context.MODE_PRIVATE)
    suspend fun sync(c: Context, body: JSONObject = JSONObject(), recovery: String? = null): Boolean {
        if (busy || !BuildConfig.TOJI_SERVER.startsWith("https://")) return false
        busy = true
        val p = prefs(c)
        val token = recovery ?: p.getString("key", null) ?: (UUID.randomUUID().toString() + UUID.randomUUID()).replace("-", "").also {
            p.edit().putString("key", it).apply()
        }
        try {
            val response = withContext(Dispatchers.IO) {
                val conn = URL(BuildConfig.TOJI_SERVER.trimEnd('/') + "/premium").openConnection() as HttpsURLConnection
                try {
                    conn.instanceFollowRedirects = false
                    conn.connectTimeout = 8000
                    conn.readTimeout = 8000
                    conn.requestMethod = "POST"
                    conn.doOutput = true
                    conn.setRequestProperty("Authorization", "Bearer $token")
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.outputStream.use { it.write(body.toString().toByteArray()) }
                    JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                } finally { conn.disconnect() }
            }
            if (recovery != null) {
                if (!response.optBoolean("active")) {
                    error = "No purchase found for this recovery code."
                    return false
                }
                p.edit().putString("key", recovery).apply()
            }
            offer = response
            paid = offer.getBoolean("active")
            p.edit().putBoolean("paid", paid).apply()
            error = ""
            return true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            error = "Could not verify. Check your connection and UTR, then retry."
            return false
        } finally { busy = false }
    }
}

@Composable
internal fun SyncPremium() {
    val c = LocalContext.current.applicationContext
    LaunchedEffect(Unit) {
        Premium.paid = Premium.prefs(c).getBoolean("paid", false)
        Premium.choice = Premium.prefs(c).getInt("style", 0)
        if (BuildConfig.TOJI_SERVER.isBlank()) return@LaunchedEffect
        while (!Premium.paid) {
            Premium.sync(c)
            delay(if (Premium.offer.optBoolean("pending")) 10000L else 60000L)
        }
    }
}

@Composable
internal fun TojiSettings() {
    val c = LocalContext.current
    val scope = rememberCoroutineScope()
    var buyer by remember { mutableStateOf("") }
    var recovery by remember { mutableStateOf("") }
    var showCode by remember { mutableStateOf(false) }
    var utr by remember { mutableStateOf("") }
    val offer = Premium.offer
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("TojiTune Premium", style = MaterialTheme.typography.titleMedium)
        Text("Music stays free and ad-free. Premium adds five player styles and three icons.")
        if (Premium.active()) {
            Text("Lifetime access • Player style")
            TextButton(onClick = { showCode = !showCode }) {
                Text(if (showCode) "Hide recovery code" else "Back up lifetime access")
            }
            if (showCode) {
                Text("Save this code privately. Anyone with it can restore your purchase.")
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(Premium.prefs(c).getString("key", "").orEmpty())
                }
            }
            Premium.names.forEachIndexed { i, name ->
                Row(Modifier.fillMaxWidth().clickable {
                    Premium.choice = i
                    Premium.prefs(c).edit().putInt("style", i).apply()
                }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(Premium.choice == i, null, Modifier.padding(12.dp))
                    Text(name)
                }
            }
        } else {
            val price = offer.optInt("price", 50)
            Text("₹$price once • Lifetime access")
            if (!offer.optBoolean("ready")) Text("Checkout unavailable. Donations do not unlock premium.")
            else {
                Text("Use a nickname. Your nickname and payment reference are stored for verification. Save your recovery code after purchase.")
                OutlinedTextField(buyer, { buyer = it.take(80) }, label = { Text("Buyer nickname") }, singleLine = true)
                Button(enabled = !Premium.busy && buyer.isNotBlank() && !offer.optBoolean("pending"), onClick = {
                    scope.launch {
                        if (Premium.sync(c, JSONObject().put("buyer", buyer)) && Premium.offer.optBoolean("ordered")) {
                            val order = Premium.offer
                            if (price != order.optInt("price")) return@launch
                            val uri = Uri.parse("upi://pay").buildUpon().appendQueryParameter("pa", order.getString("upi"))
                                .appendQueryParameter("pn", "TojiTune").appendQueryParameter("am", price.toString())
                                .appendQueryParameter("cu", "INR").appendQueryParameter("tn", "TojiTune Premium").build()
                            runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                .onFailure { Premium.error = "No UPI app available." }
                        }
                    }
                }) { Text("Pay ₹$price with UPI") }
            }
            if (offer.optBoolean("ordered")) {
                OutlinedTextField(utr, { utr = it.filter(Char::isDigit).take(12) }, label = { Text("12-digit UTR") }, singleLine = true)
                Button(enabled = utr.length == 12 && !Premium.busy, onClick = {
                    scope.launch { Premium.sync(c, JSONObject().put("utr", utr)) }
                }) { Text("Verify payment") }
                if (offer.optBoolean("pending")) Text("Waiting for payment confirmation. No need to pay again.")
            }
            if (BuildConfig.TOJI_SERVER.isNotBlank()) {
                TextButton(onClick = { showCode = !showCode }) { Text("Restore purchase") }
                if (showCode) {
                    OutlinedTextField(recovery, { recovery = it.trim().take(64) }, label = { Text("Private recovery code") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(), singleLine = true)
                    Button(enabled = !Premium.busy && recovery.matches(Regex("[0-9a-f]{64}")), onClick = {
                        scope.launch { showCode = false; Premium.sync(c, recovery = recovery); recovery = "" }
                    }) { Text("Restore") }
                }
            }
            if (Premium.error.isNotEmpty()) Text(Premium.error)
        }
        Text("Based on OpenTune by justshivv and contributors • GPL-3.0")
    }
}

@Composable
internal fun StyledTransport(playing: Boolean, previous: () -> Unit, toggle: () -> Unit, next: () -> Unit, hasNext: Boolean) {
    val i = Premium.style()
    val light = i in 2..4
    val ink = if (light) Color(0xFF171324) else Color.White
    val colors = when (i) {
        1 -> listOf(Color(0x88D4F4FF), Color(0x55223558))
        2 -> listOf(Color(0xFFE3D6FF), Color(0xFFFFC9E9))
        3 -> listOf(Color(0xFFFFDF13), Color(0xFFFFDF13))
        4 -> listOf(Color.LightGray, Color(0xFFAAAAAA))
        else -> listOf(Color(0xFF373B49), Color(0xFF080910))
    }
    val shape = RoundedCornerShape(when(i) { 3,4 -> 2.dp; 5 -> 40.dp; else -> 26.dp })
    Column(Modifier.fillMaxWidth().padding(horizontal = if (i == 5) 24.dp else 8.dp)
        .shadow(if (i == 3) 0.dp else 14.dp, shape)
        .background(Brush.linearGradient(colors), shape)
        .border(if (i == 3) 4.dp else 1.dp, if (i == 3) Color.Black else Color.White.copy(alpha=.6f), shape)
        .padding(6.dp)) {
        if (i == 4) Text("  ▶  TOJITUNE.EXE                         ▣  ×", Modifier.fillMaxWidth().background(Color(0xFF000088)), Color.White, fontSize=11.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            listOf(previous, toggle, next).forEachIndexed { n, action ->
                val face = when (i) {
                    2 -> Color(0xFFFFE4F4)
                    3 -> if (n == 1) Color.Black else Color.White
                    4 -> Color.LightGray
                    5 -> if (n == 1) Color(0xFFB4FFDC) else Color(0xFF252933)
                    else -> Color.White.copy(alpha=.18f)
                }
                val tint = when { n == 1 && i == 3 -> Color.White; n == 1 && i == 5 -> Color.Black; else -> ink }
                IconButton(action, Modifier.size(if (n == 1) 56.dp else 48.dp)
                    .shadow(if (i == 2 || i == 5) 7.dp else 0.dp, shape)
                    .background(face, shape).border(if (i == 3) 3.dp else 1.dp, if (i == 3) ink else Color.White.copy(alpha=.4f), shape),
                    enabled = n != 2 || hasNext) {
                    Text(listOf("⏮", if (playing) "Ⅱ" else "▶", "⏭")[n], color = tint.copy(alpha=if (n == 2 && !hasNext) .35f else 1f), fontSize=20.sp)
                }
            }
        }
    }
}
