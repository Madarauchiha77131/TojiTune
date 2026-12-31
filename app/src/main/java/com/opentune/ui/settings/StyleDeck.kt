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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.*
import com.opentune.data.library.LibraryStore
import com.opentune.data.model.*
import com.opentune.ui.components.*
import com.opentune.ui.player.PlayerUiState
import com.opentune.ui.player.PlayerActions
import coil3.compose.AsyncImage
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

private val gold = Color(0xFFFFCF76)
private val ink = Color(0xFF42285D)
private val blue = Color(0xFF214CFF)
private val cream = Color(0xFFFFF5DD)
private val grey = Color(0xFFC7C7C7)
private val white = Color.White
private val black = Color.Black

private fun Modifier.bevel(inset: Boolean = false) = background(grey).drawWithContent {
    drawContent()
    val w = 2.dp.toPx()
    val light = if (inset) Color.DarkGray else white
    val shade = if (inset) white else Color.DarkGray
    drawRect(light, size = Size(size.width,w))
    drawRect(light, size = Size(w,size.height))
    drawRect(shade, Offset(size.width-w,0f), Size(w,size.height))
    drawRect(shade, Offset(0f,size.height-w), Size(size.width,w))
}

private fun Modifier.frame(i:Int, shape:Shape, tint:Color = cream): Modifier = when(i) {
    1 -> background(Brush.linearGradient(listOf(white.copy(.25f),white.copy(.07f))),shape)
        .border(1.dp,white.copy(.54f),shape)
    2 -> shadow(9.dp,shape,ambientColor=ink,spotColor=ink)
        .background(Brush.linearGradient(listOf(white,tint,tint,Color(0xFFCA9FBF))),shape)
        .border(2.dp,Brush.verticalGradient(listOf(white.copy(.95f),ink.copy(.12f))),shape)
    3 -> drawBehind { translate(5.dp.toPx(),5.dp.toPx()) {
        drawOutline(shape.createOutline(size,layoutDirection,this),black)
    } }.background(tint,shape).border(3.dp,black,shape)
    4 -> bevel()
    else -> shadow(14.dp,shape).background(Brush.verticalGradient(listOf(Color(0xFF323133),Color(0xFF101012))),shape)
        .border(1.dp,Brush.linearGradient(listOf(gold,gold.copy(.25f),gold.copy(.68f))),shape)
}

@Composable
internal fun FullDeck(i:Int, state:PlayerUiState, actions:PlayerActions, position:()->Long) {
    var picker by remember { mutableStateOf(false) }
    if(picker) PremiumGallery { picker=false }
    val text = when(i){ 2 -> ink; 3,4 -> black; else -> white }
    val bg = when(i){ 1 -> Color(0xFF101D32); 2 -> Color(0xFFC3B2E4); 3 -> Color(0xFFFFD21F); 4 -> Color(0xFF0E6E6B); else -> black }
    val song = state.song
    val likes by LibraryStore.liked.collectAsState()
    val liked = likes.any { it.videoId == song.videoId }
    BoxWithConstraints(Modifier.fillMaxSize().background(bg).drawBehind {
        fun glow(c:Color,x:Float,y:Float,r:Float) = drawRect(Brush.radialGradient(
            listOf(c,Color.Transparent),Offset(size.width*x,size.height*y),size.maxDimension*r))
        when(i){
            1 -> { glow(Color(0xBB4375A2),.6f,.1f,.8f); glow(Color(0x9F00E3EA),0f,.42f,.45f); glow(Color(0xBFFF812F),.94f,.98f,.45f) }
            5 -> glow(Color(0xFF383533),.5f,.4f,.58f)
        }
    }.windowInsetsPadding(WindowInsets.safeDrawing),contentAlignment=Alignment.Center) {
        val height = maxOf(maxHeight,530.dp)
        Column(Modifier.widthIn(max=480.dp).fillMaxWidth().verticalScroll(rememberScrollState()).height(height)
            .padding(if(i==4) 12.dp else 0.dp).then(if(i==4) Modifier.bevel().padding(5.dp) else Modifier)
            .padding(horizontal=if(i==4) 0.dp else 20.dp,vertical=6.dp),
            horizontalAlignment=Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().then(if(i==4) Modifier.background(Color(0xFF002AA4)) else Modifier),
                verticalAlignment=Alignment.CenterVertically) {
                if(i==4) {
                    PixelTitle(Modifier.weight(1f).padding(8.dp).height(22.dp).semantics { contentDescription="Orbit Player" })
                    listOf("–","□","×").forEachIndexed { n,label ->
                        Box(Modifier.padding(3.dp).size(34.dp).bevel().clickable {
                            if(n==1) picker=true else actions.collapse()
                        },contentAlignment=Alignment.Center){ Text(label,color=black,fontWeight=FontWeight.Black) }
                    }
                } else {
                    TextButton(onClick=actions.collapse){ Text("⌄",color=text,fontSize=26.sp) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick={picker=true}){ Text(Premium.names[i]+"  ▾",color=text,fontWeight=FontWeight.Bold) }
                }
            }
            if(i==4) Text("File    Player    Styles ▾",Modifier.fillMaxWidth().clickable {picker=true}.padding(6.dp),black,fontFamily=FontFamily.Monospace)
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f),contentAlignment=Alignment.Center) {
                val side=minOf(maxWidth*(if(i==2 || i==4) .74f else .91f),maxHeight-(if(i==1) 54.dp else 24.dp))
                if(i==2 || i==4) Canvas(Modifier.fillMaxWidth().height(side*.52f)){
                    val unit=size.width/90
                    for(dir in listOf(-1,1)) repeat(5){ col ->
                        val x=center.x+dir*(side.toPx()/2+unit*(2+col*1.85f))
                        val h=listOf(5,9,12,7,3)[col]
                        if(i==2) drawLine(ink,Offset(x,center.y-h*unit),Offset(x,center.y+h*unit),unit,StrokeCap.Round)
                        else repeat(h){ row -> drawRect(if(row>9) Color.Red else Color(0xFF006D58),
                            Offset(x,center.y+(6-row)*unit*1.7f),Size(unit*1.4f,unit*1.4f)) }
                    }
                }
                val coverLayer=rememberLayerBackdrop()
                val frost=i==1 && backdropBlurOn()
                val shape=RoundedCornerShape(when(i){2->36.dp;3,4->0.dp;else->22.dp})
                Box(Modifier.padding(bottom=if(i==1) 42.dp else 0.dp).size(side).then(if(frost) Modifier.layerBackdrop(coverLayer) else Modifier)
                    .then(if(i==4) Modifier.bevel(true) else Modifier.frame(i,shape,Color(0xFFD9C9F2)))
                    .padding(when(i){2->10.dp;3,4->4.dp;else->2.dp}).clip(shape)) {
                    DeckArt(song)
                }
                if(i==1) CompositionLocalProvider(LocalBackdrop provides coverLayer.takeIf { frost }) {
                    DeckKeys(i,state,actions,text,Modifier.align(Alignment.BottomCenter))
                }
            }
            val panel=if(i==5) Modifier.frame(i,RoundedCornerShape(24.dp)).padding(16.dp) else Modifier.padding(horizontal=10.dp,vertical=6.dp)
            Column(Modifier.fillMaxWidth().padding(vertical=10.dp).then(panel)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    val font=if(i==4) FontFamily.Monospace else FontFamily.SansSerif
                    Column(Modifier.weight(1f).padding(end=8.dp)) {
                        Text(song.title,color=text,fontWeight=FontWeight.Black,fontFamily=font,fontSize=22.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                        Text(song.artist,color=if(i==5) gold else text.copy(.82f),fontFamily=font,fontSize=13.sp,letterSpacing=1.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                    }
                    Box(Modifier.size(48.dp).then(if(i==2) Modifier.frame(i,CircleShape,Color(0xFFFFBB9E)) else Modifier)
                        .clip(CircleShape).clickable { LibraryStore.setLiked(song,!liked) },contentAlignment=Alignment.Center) {
                        val label=if(liked) "Unlike" else "Like"
                        if(i==4) Canvas(Modifier.size(28.dp).semantics{contentDescription=label}){
                            val p=size.width/9
                            listOf(198,495,511,511,254,124,56,16).forEachIndexed { y,bits ->
                                repeat(9){ x -> if(bits and (1 shl x)!=0) drawRect(if(liked) Color.Red else Color(0xFFDC4677),Offset(x*p,y*p),Size(p,p)) }
                            }
                        } else Icon(ImageVector.vectorResource(if(liked || i==3 || i==5) AppIcons.Favorite else AppIcons.FavoriteBorder),
                            label,Modifier.size(if(liked) 32.dp else 26.dp),tint=when(i){3->blue;5->gold;2->Color(0xFF9F463C);else->white})
                        LikeFill(liked)
                    }
                }
                DeckTime(i,text,state.durationMs,position,actions.seekTo)
            }
            if(i!=1) DeckKeys(i,state,actions,text,Modifier)
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun DeckArt(song:Song) = key(song.videoId,song.thumbnailUrl) {
    val urls=remember {
        listOfNotNull(song.thumbnailUrl.artworkAt(PLAYER_ART_PX),song.thumbnailUrl,
            song.thumbnailUrl.artworkAt(ROW_ART_PX),
            song.videoId.takeIf { it.matches(Regex("[A-Za-z0-9_-]{11}")) }?.let {"https://i.ytimg.com/vi/$it/hqdefault.jpg"}
        ).filter {it.isNotBlank()}.distinct()
    }
    var index by remember {mutableIntStateOf(0)}
    Turntable(Modifier.fillMaxSize())
    urls.getOrNull(index)?.let { url -> key(url) {
        AsyncImage(url,song.title,Modifier.fillMaxSize(),contentScale=ContentScale.Crop,onError={index++})
    } }
}

@Composable
private fun DeckKeys(i:Int,state:PlayerUiState,actions:PlayerActions,text:Color,modifier:Modifier) {
    val bar=when(i){
        1 -> Modifier.glass(CircleShape,Color(0xB01E4054),swell=false).frame(i,CircleShape)
        5 -> Modifier.frame(i,CircleShape)
        else -> Modifier
    }
    Row(modifier.widthIn(max=310.dp).fillMaxWidth().then(bar).padding(vertical=9.dp,horizontal=12.dp),
        horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically) {
        repeat(3){ n ->
            val mid=n==1
            val shape=if(i==4 || (i==3 && !mid)) RectangleShape else CircleShape
            val icon=when(n){0->AppIcons.SkipPrevious;2->AppIcons.SkipNext;else->if(state.isPlaying) AppIcons.Pause else AppIcons.PlayArrow}
            Box(Modifier.size(if(mid) 70.dp else 50.dp).frame(i,shape,if(i==3 && mid) blue else cream)
                .clip(shape).clickable(onClick=when(n){0->actions.previous;2->actions.next;else->actions.togglePlay}),
                contentAlignment=Alignment.Center) {
                Icon(ImageVector.vectorResource(icon),when(n){0->"Previous";2->"Next";else->if(state.isPlaying) "Pause" else "Play"},
                    Modifier.size(if(mid) 36.dp else 24.dp),tint=if(mid && i==3) white else text)
            }
        }
    }
}

@Composable
private fun DeckTime(i:Int,text:Color,total:Long,position:()->Long,seek:(Long)->Unit) {
    var drag by remember(total){mutableStateOf<Float?>(null)}
    val duration=total.coerceAtLeast(1L)
    val fraction=drag ?: (position().toFloat()/duration).coerceIn(0f,1f)
    val accent=when(i){3->blue;4->Color(0xFF42FEC1);5->gold;else->text}
    Box(Modifier.fillMaxWidth().height(44.dp),contentAlignment=Alignment.Center) {
        val track=when(i){
            3 -> Modifier.height(14.dp).background(white).border(3.dp,black)
            4 -> Modifier.height(18.dp).bevel(true).padding(3.dp).background(Color.DarkGray)
            else -> Modifier.height(4.dp).background(text.copy(.25f),CircleShape)
        }
        Canvas(Modifier.fillMaxWidth().padding(horizontal=10.dp).then(track)){
            val x=size.width*fraction
            if(i==4) repeat((fraction*36).toInt()){ n ->
                drawRect(accent,Offset(n*size.width/36,0f),Size(size.width/40,size.height))
            } else {
                drawRect(accent,size=Size(x,size.height))
                if(i==3) drawRect(black,Offset(x-6.dp.toPx(),-5.dp.toPx()),Size(12.dp.toPx(),24.dp.toPx()))
                else drawCircle(accent,5.dp.toPx(),Offset(x,center.y))
            }
        }
        Slider(fraction,{drag=it},Modifier.fillMaxWidth().alpha(0f),enabled=total>0,
            onValueChangeFinished={drag?.let {seek((it*duration).toLong())};drag=null})
    }
    fun time(ms:Long)="${ms/60000}:"+(ms/1000%60).toString().padStart(2,'0')
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
        listOf(time((duration*fraction).toLong()),if(total>0) time(total) else "--:--").forEach {
            Text(it,color=text,fontSize=12.sp,fontFamily=FontFamily.Monospace)
        }
    }
}
@Composable
private fun PixelTitle(modifier: Modifier) {
    val letters = remember {
        val glyphs = mapOf(
            'R' to "75765", 'B' to "65656", 'P' to "75744", 'L' to "44447", 'A' to "25755", 'Y' to "55222", ' ' to "00000",
            'T' to "72222", 'O' to "75557", 'J' to "11152", 'I' to "72227",
            'U' to "55557", 'N' to "57775", 'E' to "74747", '.' to "00002", 'X' to "55255"
        )
        "ORBIT PLAYER".map { glyphs.getValue(it) }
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
