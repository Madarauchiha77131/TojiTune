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
    var testing by mutableStateOf(false)
    const val TRIAL_MS = 48L * 60 * 60 * 1000
    var trialEnd by mutableLongStateOf(0L)
    var trial by mutableStateOf(false)
    fun trialValid(end: Long, now: Long) = end > now && end - now in 1L..TRIAL_MS
    fun active() = paid || trial || (BuildConfig.DEBUG && testing)
    fun select(c: Context, index: Int) {
        if (index != 0 && !active()) return
        choice = index
        prefs(c).edit().putInt("style", index).apply()
    }
    fun verifyOwner(input: String): Boolean {
        if (!BuildConfig.DEBUG) return false
        val hash = java.security.MessageDigest.getInstance("SHA-256").digest(input.trim().lowercase().toByteArray())
        return hash.joinToString("") { "%02x".format(it.toInt() and 255) } == "ffa7ab0e1d4be59f5cf5d2732788563b18b4caa89778d6b1766b17bc4d68bee4"
    }
    fun style() = if (active()) choice.coerceIn(0, names.lastIndex) else 0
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
        Premium.trialEnd = Premium.prefs(c).getLong("trialEnd", 0L)
    }
    LaunchedEffect(Premium.trialEnd) {
        while (true) {
            val now = System.currentTimeMillis()
            val left = Premium.trialEnd - now
            Premium.trial = Premium.trialValid(Premium.trialEnd, now)
            if (!Premium.trial) break
            delay(minOf(left, 60000L))
        }
        if (Premium.trialEnd != 0L && !Premium.prefs(c).getBoolean("paid", false) && !Premium.prefs(c).getBoolean("ownerTest", false) && AppIcon.selected(c).ordinal in 1..3) {
            runCatching { selectAppIcon(c, AppIcon.Classic) }
        }
    }
    LaunchedEffect(Unit) {
        Premium.paid = Premium.prefs(c).getBoolean("paid", false)
        Premium.testing = BuildConfig.DEBUG && Premium.prefs(c).getBoolean("ownerTest", false)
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
        if (Premium.paid) {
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
            Text("UPI  •  " + offer.optString("upi", BuildConfig.TOJI_UPI))
            if (!offer.optBoolean("ready")) Text("Payment verification is offline. Please do not send money until checkout is available.")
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

    }
}

@Composable
internal fun PremiumGallery(close: () -> Unit) {
    val context = LocalContext.current
    var prompt by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    val active = Premium.active()
    val captions = listOf("", "Frosted glass", "Pink and lilac", "Bold yellow", "Desktop window", "Floating bar")
    androidx.compose.ui.window.Dialog(onDismissRequest = close,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.padding(16.dp).widthIn(max = 480.dp).fillMaxWidth().fillMaxHeight(.9f),
            shape = RoundedCornerShape(26.dp)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Premium styles", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = close) { Text("Done") }
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(when {
                        Premium.paid -> "Lifetime access"
                        Premium.testing -> "Owner test active • No payment made"
                        Premium.trial -> "Free trial • No automatic renewal"
                        else -> "Locked previews • ₹50 lifetime"
                    }, color = MaterialTheme.colorScheme.primary)
                    Text("These styles change the controls in the expanded portrait player. Music stays free.")
                    TrialOffer()
                    if (BuildConfig.DEBUG && !Premium.paid) {
                        if (Premium.testing) {
                            OutlinedButton(onClick = {
                                Premium.select(context, 0)
                                if (!Premium.trial && AppIcon.selected(context).ordinal in 1..3) {
                                    runCatching { selectAppIcon(context, AppIcon.Classic) }
                                }
                                Premium.testing = false
                                Premium.prefs(context).edit().remove("ownerTest").apply()
                            }) { Text("End owner test") }
                        } else if (!prompt) {
                            OutlinedButton(onClick = { prompt = true }) { Text("Owner test unlock") }
                        } else {
                            OutlinedTextField(input, { input = it.trim(); invalid = false },
                                label = { Text("Private owner code") }, singleLine = true,
                                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                                isError = invalid, modifier = Modifier.fillMaxWidth())
                            if (invalid) Text("Invalid owner code", color = MaterialTheme.colorScheme.error)
                            Button(onClick = {
                                if (Premium.verifyOwner(input)) {
                                    Premium.testing = true
                                    Premium.prefs(context).edit().putBoolean("ownerTest", true).apply()
                                    Premium.select(context, 2)
                                    prompt = false
                                    input = ""
                                } else invalid = true
                            }) { Text("Unlock and try pink Claymorphism") }
                        }
                    }
                    if (active) {
                        TextButton(onClick = { Premium.select(context, 0) }) {
                            Text(if (Premium.style() == 0) "Original • Selected" else "Use original controls")
                        }
                    }
                    for (index in 1..5) {
                        val selected = Premium.style() == index
                        val shape = RoundedCornerShape(20.dp)
                        Column(Modifier.fillMaxWidth().background(Color.Black, shape)
                            .border(if (selected) 2.dp else 1.dp, if (selected) Color(0xFF8CFBDA) else Color(0xFF464960), shape)
                            .clickable(enabled = active) { Premium.select(context, index) }
                            .padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box {
                                StyledTransport(true, {}, {}, {}, true, index, preview = true)
                                if (active) Box(Modifier.matchParentSize().clickable { Premium.select(context, index) })
                            }
                            val status = when { selected -> "Selected"; active -> "Tap to apply"; else -> "Locked" }
                            Text(captions[index] + "  •  " + status, Modifier.padding(horizontal = 14.dp),
                                if (selected) Color(0xFF8CFBDA) else Color(0xFFE0E1F0), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrialOffer() {
    val c = LocalContext.current
    if (Premium.paid || Premium.testing) return
    if (Premium.trialEnd == 0L) {
        Text("48 hours of Premium on this installation. No card, autopay or automatic charge.")
        Button(onClick = {
            if (Premium.trialEnd == 0L) {
                val end = System.currentTimeMillis() + Premium.TRIAL_MS
                Premium.prefs(c).edit().putLong("trialEnd", end).apply()
                Premium.trialEnd = end
                Premium.trial = true
                Premium.select(c, 2)
            }
        }) { Text("Start 2-day free trial") }
    } else if (Premium.trial) {
        Text("Trial ends " + java.text.DateFormat.getDateTimeInstance().format(java.util.Date(Premium.trialEnd)))
    } else Text("Trial ended • Free playback continues")
}

@Composable
internal fun PaymentPage(close: () -> Unit) {
    var gallery by remember { mutableStateOf(false) }
    if (gallery) PremiumGallery { gallery = false }
    else androidx.compose.ui.window.Dialog(onDismissRequest = close,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.padding(14.dp).widthIn(max = 480.dp).fillMaxWidth().fillMaxHeight(.88f), shape = RoundedCornerShape(30.dp)) {
            Column(Modifier.background(com.opentune.ui.components.oceanSurface()).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Subscription", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                    TextButton(onClick = close) { Text("Done") }
                }
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("₹50  /  Lifetime", style = MaterialTheme.typography.headlineMedium)
                    Text("One payment. No recurring charges.")
                    TrialOffer()
                    OutlinedButton(onClick = { gallery = true }) { Text("Explore all five styles") }
                    TojiSettings()
                }
            }
        }
    }
}

@Composable
internal fun SubscriptionEntry() {
    var open by remember { mutableStateOf(false) }
    if (open) PaymentPage { open = false }
    val rim = RoundedCornerShape(26.dp)
    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth()
        .shadow(6.dp, rim).background(Brush.linearGradient(listOf(Color(0xFF143E55), Color(0xFF183048), Color(0xFF312E52))), rim)
        .border(1.dp, Brush.linearGradient(listOf(Color(0xAADEF9FF),Color(0x244FAACD),Color(0x779F9BE9))),rim)
        .clickable { open = true }.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        com.opentune.ui.components.Turntable(Modifier.size(46.dp))
        Column(Modifier.weight(1f)) {
            Text("Premium subscription", color = Color.White, style = MaterialTheme.typography.titleMedium)
            Text(when {
                Premium.paid -> "Lifetime access"
                Premium.testing -> "Owner test active"
                Premium.trial -> "Free trial active"
                Premium.trialEnd != 0L -> "₹50 lifetime"
                else -> "2 days free  •  ₹50 lifetime"
            },color = Color(0xFFA9E8FA),style = MaterialTheme.typography.bodyMedium)
        }
        Text("›", color = Color.White,fontSize = 28.sp)
    }
}
