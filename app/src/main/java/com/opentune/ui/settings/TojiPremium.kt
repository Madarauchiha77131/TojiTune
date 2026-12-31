package com.opentune.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.opentune.ui.components.SettingsGlassLayer
import com.opentune.ui.components.Turntable
import com.opentune.ui.components.settingsLens
import java.math.BigDecimal

internal object Premium {
    val names = listOf("Original", "Glassmorphism", "Claymorphism", "Neubrutalism", "Retro OS", "Spatial UI")
    private var choice by mutableIntStateOf(0)
    fun style() = choice
    fun select(c: Context, index: Int) {
        require(index in names.indices)
        choice = index
        c.getSharedPreferences("toji", Context.MODE_PRIVATE).edit().putInt("style", index).apply()
    }
    fun load(c: Context) {
        choice = c.getSharedPreferences("toji", Context.MODE_PRIVATE).getInt("style",0).coerceIn(0,names.lastIndex)
    }
}

@Composable
internal fun SyncPremium() {
    val c = LocalContext.current
    LaunchedEffect(Unit) { Premium.load(c) }
}

internal fun donationAmount(input: String): String? {
    val value = input.trim()
    if (!Regex("[0-9]{1,7}([.][0-9]{1,2})?").matches(value)) return null
    return value.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }?.setScale(2)?.toPlainString()
}

@Composable
private fun GlassDialog(title: String, close: () -> Unit, body: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.padding(12.dp).widthIn(max = 500.dp).fillMaxWidth().fillMaxHeight(.88f), shape = RoundedCornerShape(30.dp)) {
            SettingsGlassLayer {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Text(title,Modifier.weight(1f),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                        TextButton(onClick=close,modifier=Modifier.settingsLens()) { Text("Done") }
                    }
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical=12.dp),
                        verticalArrangement=Arrangement.spacedBy(12.dp),content=body)
                }
            }
        }
    }
}

@Composable
internal fun PremiumGallery(close: () -> Unit) {
    val c = LocalContext.current
    val colors = listOf(0xFF426273,0xFF77DAFE,0xFFE9AAD9,0xFFFFD21F,0xFF0E827D,0xFFCBA665)
    GlassDialog("Player styles",close) {
        Text("Lifetime Premium  •  Active",fontWeight=FontWeight.Bold)
        Text("Choose a full-screen player. Original restores your regular player layout.")
        Premium.names.forEachIndexed { i, name ->
            Row(Modifier.fillMaxWidth().settingsLens().clickable { Premium.select(c,i); close() }.padding(14.dp),
                verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(36.dp).background(Color(colors[i]),RoundedCornerShape(if (i in 3..4) 3.dp else 14.dp)))
                Text(name,Modifier.weight(1f),fontWeight=FontWeight.SemiBold)
                RadioButton(Premium.style()==i,null)
            }
        }
    }
}

@Composable
internal fun PaymentPage(close: () -> Unit) {
    val context = LocalContext.current
    var gallery by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    val upi = "Samar-madarauchiha@fam"
    if (gallery) PremiumGallery { gallery = false }
    else GlassDialog("Lifetime Premium",close) {
        Text("Active for everyone",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
        Text("All five players and every launcher icon are yours to use.")
        TextButton(onClick={ gallery=true },modifier=Modifier.fillMaxWidth().settingsLens()) { Text("Choose a player style") }
        HorizontalDivider()
        Text("Optional donation",style=MaterialTheme.typography.titleLarge)
        androidx.compose.foundation.text.selection.SelectionContainer { Text(upi) }
        Text("Choose an amount or enter your own. Only your UPI app can authorize a transfer.")
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            listOf("25","50","100").forEach { v ->
                TextButton(onClick={amount=v;error=false},modifier=Modifier.weight(1f).settingsLens()) { Text("₹$v") }
            }
        }
        OutlinedTextField(amount,{amount=it;error=false},Modifier.fillMaxWidth(),label={ Text("Amount in ₹") },
            singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),
            isError=amount.isNotEmpty() && donationAmount(amount)==null)
        val value=donationAmount(amount)
        TextButton(enabled=value!=null, modifier=Modifier.fillMaxWidth().settingsLens(),onClick={
            val uri=Uri.parse("upi://pay").buildUpon().appendQueryParameter("pa",upi)
                .appendQueryParameter("pn","TojiTune").appendQueryParameter("am",value)
                .appendQueryParameter("cu","INR").appendQueryParameter("tn","Optional donation").build()
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW,uri)) }.onFailure { error=true }
        }) { Text(if(value==null) "Confirm amount" else "Confirm ₹$value in UPI app") }
        if(error) Text("No UPI app could open this request.",color=MaterialTheme.colorScheme.error)
    }
}

@Composable
internal fun SubscriptionEntry() {
    var open by remember { mutableStateOf(false) }
    if(open) PaymentPage {open=false}
    Row(Modifier.padding(horizontal=16.dp,vertical=8.dp).fillMaxWidth()
        .background(Color(0xED163447),RoundedCornerShape(24.dp))
        .border(1.dp,Color(0x55BDFFFF),RoundedCornerShape(24.dp))
        .clickable {open=true}.padding(16.dp),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        Turntable(Modifier.size(44.dp))
        Column(Modifier.weight(1f)) {
            Text("Lifetime Premium",color=Color.White,fontWeight=FontWeight.Bold)
            Text("Active  •  Styles and optional donation",color=Color(0xFFAFE6F5),style=MaterialTheme.typography.bodyMedium)
        }
        Text("›",color=Color.White)
    }
}
