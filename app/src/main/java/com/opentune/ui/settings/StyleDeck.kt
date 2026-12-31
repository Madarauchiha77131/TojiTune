package com.opentune.ui.settings

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import com.opentune.ui.theme.AppIcons

@Composable
internal fun StyledTransport(
    playing: Boolean, previous: () -> Unit, toggle: () -> Unit, next: () -> Unit,
    hasNext: Boolean, i: Int = Premium.style(), preview: Boolean = false,
    liked: Boolean = true, like: () -> Unit = {}, progress: () -> Float = { .62f },
) {
    if (i !in 1..5) return
    val glass = i == 1
    val clay = i == 2
    val bold = i == 3
    val retro = i == 4
    val spatial = i == 5
    val shell = RoundedCornerShape(when(i) { 2 -> 34.dp; 3,4 -> 2.dp; 5 -> 38.dp; else -> 24.dp })
    val tones = when(i) {
        1 -> listOf(0xCE89A6BF,0xB43E566F,0xCC25384F)
        2 -> listOf(0xFFFFEEFA,0xFFF5CCE6,0xFFCBB9F7)
        3 -> listOf(0xFFFFDF13,0xFFFFDF13)
        4 -> listOf(0xFFE0DFD6,0xFFBABBB6)
        else -> listOf(0xFF525761,0xFF292D34,0xFF111316)
    }.map { Color(it) }
    val rim = when {
        spatial -> listOf(Color.White, Color.DarkGray, Color(0xFFCACFD5), Color.DarkGray)
        bold -> listOf(Color.Black,Color.Black)
        retro -> listOf(Color.White,Color(0xFF484949))
        else -> listOf(Color.White.copy(.88f), Color.White.copy(.26f))
    }
    Column(Modifier.fillMaxWidth().background(Color.Black).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(Premium.names[i],Modifier.weight(1f),Color.White,fontSize=18.sp,fontWeight=FontWeight.ExtraBold,maxLines=1)
            Text("0$i/05",color=Color(0xFFFFCF68),fontWeight=FontWeight.Bold,fontSize=14.sp)
        }
        Column(Modifier.fillMaxWidth().graphicsLayer {
            if (spatial) { rotationX = 12f; rotationZ = -2f; cameraDistance = 16f * density }
        }.background(Brush.linearGradient(tones),shell)
            .border(if (bold) 4.dp else if (retro || spatial) 2.dp else 1.dp, Brush.linearGradient(rim),shell)
            .padding(horizontal = 6.dp, vertical = if (clay || spatial) 12.dp else 7.dp)) {
            if (retro) {
                Row(Modifier.fillMaxWidth().background(Color(0xFF1237B6)).padding(horizontal=6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    PixelTitle(Modifier.weight(1f).height(12.dp))
                    Text("▁ □ ×", color=Color.White,fontFamily=FontFamily.Monospace,fontSize=12.sp,lineHeight=15.sp)
                }
                Canvas(Modifier.fillMaxWidth().padding(vertical = 3.dp).height(10.dp).background(Color(0xFF102523))) {
                    val pct = progress().coerceIn(0f,1f)
                    val w = size.width / 42
                    repeat(34) { n ->
                        drawRect(if (n < 34*pct) Color(0xFF89FFD1) else Color(0xFF34564B),
                            Offset(n*w+1f,2f), Size(w*.78f,size.height-4f))
                    }
                    repeat(6) { n ->
                        val h = size.height * (.22f + ((n*3 + (pct*1000).toInt())%7)*.1f)
                        drawRect(Color(0xFFF6CA4E), Offset((35+n)*w,size.height-h),Size(w*.65f,h))
                    }
                }
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically) {
                listOf(previous, toggle, next, like).forEachIndexed { n, action ->
                    val center = n == 1
                    val heart = n == 3
                    val shape = if (retro || (bold && !center)) RoundedCornerShape(1.dp) else CircleShape
                    val face = when {
                        clay -> Color(0xFFFFF6E9)
                        bold && center -> Color(0xFF2977FF)
                        bold -> Color.White
                        retro -> Color(0xFFDAD8CE)
                        glass -> Color.White.copy(if (center) .32f else .16f)
                        else -> Color(0xFF343940)
                    }
                    val ink = when {
                        heart && liked && clay -> Color(0xFFF48F72)
                        heart && liked -> Color(0xFFFC496E)
                        glass || spatial || (bold && center) -> Color.White
                        clay -> Color(0xFF765985)
                        else -> Color.Black
                    }
                    val edge = if (bold) 3.dp else if (retro) 2.dp else 1.dp
                    val stroke = if (bold) listOf(Color.Black,Color.Black) else if (retro) listOf(Color.White,Color.DarkGray) else rim
                    Box(Modifier.size(if (center && !retro) 54.dp else 46.dp)) {
                        if (bold) Box(Modifier.matchParentSize().offset(3.dp,3.dp).background(Color.Black,shape))
                        IconButton(onClick = action, enabled = !preview && (n != 2 || hasNext),
                            modifier = Modifier.matchParentSize()
                                .shadow(if (clay || spatial) 6.dp else 0.dp, shape)
                                .background(face,shape).border(edge,Brush.linearGradient(stroke),shape)) {
                            if (retro && heart) {
                                Canvas(Modifier.size(22.dp)) {
                                    val u = size.width/9
                                    listOf("011101110","111111111","111111111","011111110","001111100","000111000","000010000").forEachIndexed { y,row ->
                                        row.forEachIndexed { x,b -> if (b == '1') drawRect(if (liked) ink else Color.Gray,Offset(x*u,(y+1)*u), Size(u+.3f,u+.3f)) }
                                    }
                                }
                            } else {
                                val res = when(n) {
                                    0 -> AppIcons.SkipPrevious
                                    1 -> if (playing) AppIcons.Pause else AppIcons.PlayArrow
                                    2 -> AppIcons.SkipNext
                                    else -> if (liked) AppIcons.Favorite else AppIcons.FavoriteBorder
                                }
                                Icon(ImageVector.vectorResource(res), listOf("Previous", if (playing) "Pause" else "Play","Next",if (liked) "Unlike" else "Like")[n],
                                    Modifier.size(if (center) 28.dp else 22.dp), tint=ink.copy(alpha=if (n==2 && !hasNext) .35f else 1f))
                            }
                            if (heart && !preview) com.opentune.ui.components.LikeFill(liked)
                        }
                    }
                }
            }
        }
    }
}

// Five-row bitmap lettering for the Retro OS title bar.
@Composable
private fun PixelTitle(modifier: Modifier) {
    val letters = remember {
        val glyphs = mapOf(
            'T' to "72222", 'O' to "75557", 'J' to "11152", 'I' to "72227",
            'U' to "55557", 'N' to "57775", 'E' to "74747", '.' to "00002", 'X' to "55255"
        )
        "TOJITUNE.EXE".map { glyphs.getValue(it) }
    }
    Canvas(modifier) {
        val px = minOf(size.height/6, size.width/48)
        letters.forEachIndexed { index, rows ->
            rows.forEachIndexed { row, bits ->
                repeat(3) { col ->
                    if (bits.digitToInt() and (4 shr col) != 0)
                        drawRect(Color.White, Offset((index*4+col)*px,(row+.5f)*px),Size(px,px))
                }
            }
        }
    }
}
