package com.devlexis.ayuplayer

import android.Manifest
import android.content.ComponentName
import android.content.ContentUris
import android.content.pm.PackageManager
import android.media.audiofx.Equalizer
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private data class Song(val id:Long,val title:String,val artist:String,val album:String,val duration:Long,val uri:android.net.Uri)
private val bg=Color(0xFF090B12)
private val violet=Color(0xFFB9A7FF)
private val aqua=Color(0xFF73DCE4)

class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);window.statusBarColor=android.graphics.Color.TRANSPARENT;window.navigationBarColor=android.graphics.Color.TRANSPARENT;setContent{AyuTheme{MusicHome()}}}
}
@Composable private fun AyuTheme(content: @Composable () -> Unit){MaterialTheme(colorScheme=darkColorScheme(primary=violet,secondary=aqua,background=bg,surface=Color(0xFF171B29)),content=content)}

@Composable private fun MusicHome(){
 val context=androidx.compose.ui.platform.LocalContext.current
 val prefs=remember{context.getSharedPreferences("ayu_player",0)}
 var songs by remember{mutableStateOf<List<Song>>(emptyList())}
 var query by remember{mutableStateOf("")}
 var tab by remember{mutableStateOf("ALL")}
 var controller by remember{mutableStateOf<MediaController?>(null)}
 var current by remember{mutableStateOf<Song?>(null)}
 var playing by remember{mutableStateOf(false)}
 var position by remember{mutableLongStateOf(0L)}
 var duration by remember{mutableLongStateOf(1L)}
 var showPlayer by remember{mutableStateOf(false)}
 var showEq by remember{mutableStateOf(false)}
 var loading by remember{mutableStateOf(true)}
 var favourites by remember{mutableStateOf(prefs.getStringSet("favourites",emptySet())?.toSet()?:emptySet())}
 val permission=if(Build.VERSION.SDK_INT>=33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
 var granted by remember{mutableStateOf(ContextCompat.checkSelfPermission(context,permission)==PackageManager.PERMISSION_GRANTED)}
 val launcher=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){ok->granted=ok;loading=true}
 LaunchedEffect(Unit){
  val token=SessionToken(context,ComponentName(context,PlaybackService::class.java))
  val future=MediaController.Builder(context,token).buildAsync()
  future.addListener({runCatching{controller=future.get()}},MoreExecutors.directExecutor())
 }
 LaunchedEffect(granted,loading){
  if(granted){songs=scanSongs(context);loading=false}else loading=false
 }
 LaunchedEffect(controller){
  val p=controller?:return@LaunchedEffect
  while(true){playing=p.isPlaying;position=p.currentPosition.coerceAtLeast(0);duration=p.duration.takeIf{it>0}?:1;val i=p.currentMediaItemIndex;if(i in songs.indices)current=songs[i];delay(350)}
 }
 val shown=remember(songs,query,tab,favourites){songs.filter{(it.title+" "+it.artist+" "+it.album).contains(query,true)&&(tab!="FAVOURITES"||favourites.contains(it.id.toString()))}}
 fun play(song:Song){
  val p=controller?:return
  val queue=songs.map{MediaItem.Builder().setUri(it.uri).setMediaMetadata(MediaMetadata.Builder().setTitle(it.title).setArtist(it.artist).setAlbumTitle(it.album).build()).build()}
  p.setMediaItems(queue,songs.indexOfFirst{it.id==song.id}.coerceAtLeast(0),0);p.prepare();p.play();current=song;showPlayer=true
 }
 fun favourite(song:Song){val next=favourites.toMutableSet();if(!next.add(song.id.toString()))next.remove(song.id.toString());favourites=next;prefs.edit().putStringSet("favourites",next).apply()}
 Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(bg,Color(0xFF19182D),Color(0xFF0A1920))))){
  Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal=17.dp)){
   Row(Modifier.fillMaxWidth().padding(top=15.dp,bottom=19.dp),verticalAlignment=Alignment.CenterVertically){
    Column(Modifier.weight(1f)){Text("AYU PLAYER",color=violet,fontSize=11.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=3.sp);Text("Music, uninterrupted.",color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Bold)}
    Box(Modifier.size(45.dp).clip(CircleShape).background(Color.White.copy(.08f)).border(1.dp,Color.White.copy(.12f),CircleShape),contentAlignment=Alignment.Center){Icon(Icons.Default.GraphicEq,null,tint=aqua,modifier=Modifier.size(25.dp))}
   }
   Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(Color.White.copy(.07f)).padding(horizontal=13.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
    Icon(Icons.Default.Search,null,tint=Color(0xFF9BA5BB));Spacer(Modifier.width(9.dp))
    BasicTextField(query,{query=it},singleLine=true,textStyle=androidx.compose.ui.text.TextStyle(color=Color.White,fontSize=14.sp),modifier=Modifier.weight(1f),decorationBox={inner->if(query.isEmpty())Text("Search songs, artists, albums...",color=Color(0xFF778198),fontSize=12.sp);inner()})
    if(query.isNotEmpty())Icon(Icons.Default.Close,"Clear",tint=Color.LightGray,modifier=Modifier.clickable{query=""})
   }
   Row(Modifier.fillMaxWidth().padding(top=16.dp,bottom=10.dp),verticalAlignment=Alignment.CenterVertically){
    listOf("ALL","FAVOURITES").forEach{item->val active=tab==item;Text(if(item=="ALL")"All songs · ${songs.size}" else "♥ Favourites",color=if(active)bg else Color(0xFFB8C0D2),fontSize=11.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(end=8.dp).clip(RoundedCornerShape(30.dp)).background(if(active)violet else Color.White.copy(.07f)).clickable{tab=item}.padding(horizontal=15.dp,vertical=10.dp))}
    Spacer(Modifier.weight(1f));IconButton(onClick={loading=true}){Icon(Icons.Default.Refresh,"Refresh library",tint=aqua)}
   }
   Row(Modifier.fillMaxWidth().padding(bottom=8.dp),verticalAlignment=Alignment.CenterVertically){Text(if(tab=="ALL")"YOUR LIBRARY" else "SAVED TRACKS",color=Color(0xFF8D98B0),fontSize=10.sp,fontWeight=FontWeight.Bold,letterSpacing=1.5.sp);Spacer(Modifier.weight(1f));Text("${shown.size} TRACKS",color=Color(0xFF68748C),fontSize=9.sp)}
   when{
    !granted->Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(Icons.Default.LibraryMusic,null,tint=violet,modifier=Modifier.size(48.dp));Text("Your music library",color=Color.White,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=12.dp));Text("Allow audio access to scan songs on this device.",color=Color(0xFF8D98B0),fontSize=12.sp);TextButton(onClick={launcher.launch(permission)}){Text("GRANT ACCESS",color=aqua)}}}
    loading->Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){CircularProgressIndicator(color=violet)}
    shown.isEmpty()->Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.Center){Column(horizontalAlignment=Alignment.CenterHorizontally){Icon(if(tab=="ALL")Icons.Default.LibraryMusic else Icons.Default.FavoriteBorder,null,tint=violet,modifier=Modifier.size(48.dp));Text(if(tab=="ALL")"No audio found" else "No favourites yet",color=Color.White,fontWeight=FontWeight.Bold,modifier=Modifier.padding(top=12.dp));Text(if(tab=="ALL")"Add music files to your phone, then refresh." else "Tap the heart on a song to save it.",color=Color(0xFF8D98B0),fontSize=12.sp)}}
    else->LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(bottom=10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){items(shown, key = { it.id }){song->SongRow(song,current?.id==song.id&&playing,favourites.contains(song.id.toString()),{play(song)},{favourite(song)})}}
   }
   current?.let{MiniPlayer(it,playing,position,duration,{showPlayer=true},{if(playing)controller?.pause() else controller?.play()})}
   Text("LOCAL  •  PRIVATE  •  OFFLINE",color=Color(0xFF58647B),fontSize=9.sp,letterSpacing=2.sp,modifier=Modifier.align(Alignment.CenterHorizontally).padding(vertical=10.dp))
  }
  if(showPlayer&&current!=null)FullPlayer(current!!,playing,position,duration,{showPlayer=false},{controller?.seekTo(it)},{controller?.seekToPreviousMediaItem()},{controller?.seekToNextMediaItem()},{if(playing)controller?.pause() else controller?.play()},{controller?.shuffleModeEnabled=!(controller?.shuffleModeEnabled?:false)},{showEq=true})
  if(showEq)EqualizerDialog(PlaybackService.audioSessionId){showEq=false}
 }
}

@Composable private fun SongRow(song:Song,active:Boolean,fav:Boolean,play:()->Unit,like:()->Unit){
 Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(if(active)Color(0xFF29233F)else Color.White.copy(.055f)).border(1.dp,if(active)violet.copy(.3f)else Color.White.copy(.04f),RoundedCornerShape(17.dp)).clickable{play()}.padding(11.dp),verticalAlignment=Alignment.CenterVertically){
  Box(Modifier.size(45.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(Color(0xFF69568E),Color(0xFF245D69)))),contentAlignment=Alignment.Center){Icon(Icons.Default.MusicNote,null,tint=Color.White,modifier=Modifier.size(23.dp))}
  Column(Modifier.weight(1f).padding(horizontal=11.dp)){Text(song.title,color=Color.White,fontWeight=FontWeight.SemiBold,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis);Text("${song.artist} · ${song.album}",color=Color(0xFF8F9AB1),fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=3.dp))}
  IconButton(onClick=like,modifier=Modifier.size(33.dp)){Icon(if(fav)Icons.Default.Favorite else Icons.Default.FavoriteBorder,null,tint=if(fav)Color(0xFFFF83A6)else Color(0xFF8994AA),modifier=Modifier.size(18.dp))}
  Text(clock(song.duration),color=Color(0xFF8490A7),fontSize=10.sp)
 }
}
@Composable private fun MiniPlayer(song:Song,playing:Boolean,pos:Long,dur:Long,open:()->Unit,toggle:()->Unit){
 Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(19.dp)).background(Brush.horizontalGradient(listOf(Color(0xFF29213F),Color(0xFF172C39)))).border(1.dp,violet.copy(.25f),RoundedCornerShape(19.dp)).clickable{open()}.padding(horizontal=13.dp,vertical=8.dp)){
  Row(verticalAlignment=Alignment.CenterVertically){Icon(Icons.Default.Album,null,tint=aqua,modifier=Modifier.size(31.dp));Column(Modifier.weight(1f).padding(horizontal=9.dp)){Text(song.title,color=Color.White,fontWeight=FontWeight.Bold,fontSize=12.sp,maxLines=1);Text(song.artist,color=Color(0xFF9DA8BE),fontSize=10.sp,maxLines=1)};IconButton(onClick=toggle){Icon(if(playing)Icons.Default.Pause else Icons.Default.PlayArrow,null,tint=Color.White)};Icon(Icons.Default.ExpandLess,null,tint=Color(0xFF9DA8BE))}
  LinearProgressIndicator(progress={(pos.toFloat()/dur.coerceAtLeast(1)).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth().height(2.dp).clip(CircleShape),color=aqua,trackColor=Color.White.copy(.12f))
 }
}
@Composable private fun FullPlayer(song:Song,playing:Boolean,pos:Long,dur:Long,close:()->Unit,seek:(Long)->Unit,prev:()->Unit,next:()->Unit,toggle:()->Unit,shuffle:()->Unit,equalizer:()->Unit){
 var shuffleOn by remember{mutableStateOf(false)}
 Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF1B1930),bg)))){
  Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal=23.dp),horizontalAlignment=Alignment.CenterHorizontally){
   Row(Modifier.fillMaxWidth().padding(vertical=7.dp),verticalAlignment=Alignment.CenterVertically){IconButton(onClick=close){Icon(Icons.Default.KeyboardArrowDown,"Close",tint=Color.White)};Spacer(Modifier.weight(1f));Text("NOW PLAYING",color=Color(0xFF9BA6BD),fontSize=10.sp,letterSpacing=2.sp);Spacer(Modifier.weight(1f));IconButton(onClick=equalizer){Icon(Icons.Default.Tune,"Equalizer",tint=aqua)}}
   Spacer(Modifier.weight(.5f))
   Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(32.dp)).background(Brush.linearGradient(listOf(Color(0xFF67518E),Color(0xFF245A68),Color(0xFF151C32)))).border(1.dp,Color.White.copy(.17f),RoundedCornerShape(32.dp)),contentAlignment=Alignment.Center){Icon(Icons.Default.GraphicEq,null,tint=Color.White,modifier=Modifier.size(125.dp))}
   Spacer(Modifier.height(30.dp));Text(song.title,color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis);Text(song.artist,color=Color(0xFF9BA6BD),fontSize=14.sp,modifier=Modifier.padding(top=7.dp))
   Spacer(Modifier.height(26.dp));Slider(value=pos.toFloat().coerceIn(0f,dur.toFloat()),onValueChange={seek(it.toLong())},valueRange=0f..dur.toFloat(),colors=SliderDefaults.colors(thumbColor=aqua,activeTrackColor=aqua,inactiveTrackColor=Color.White.copy(.16f)))
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(clock(pos),color=Color(0xFF8894AB),fontSize=10.sp);Text(clock(dur),color=Color(0xFF8894AB),fontSize=10.sp)}
   Spacer(Modifier.height(20.dp));Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){
    IconButton(onClick={shuffleOn=!shuffleOn;shuffle()}){Icon(Icons.Default.Shuffle,null,tint=if(shuffleOn)aqua else Color(0xFF8792A8))}
    IconButton(onClick=prev,modifier=Modifier.size(50.dp)){Icon(Icons.Default.SkipPrevious,null,tint=Color.White,modifier=Modifier.size(37.dp))}
    val scale by animateFloatAsState(if(playing)1f else .96f,label="play")
    Box(Modifier.size(74.dp).scale(scale).clip(CircleShape).background(Brush.linearGradient(listOf(violet,aqua))).clickable{toggle()},contentAlignment=Alignment.Center){Icon(if(playing)Icons.Default.Pause else Icons.Default.PlayArrow,null,tint=bg,modifier=Modifier.size(40.dp))}
    IconButton(onClick=next,modifier=Modifier.size(50.dp)){Icon(Icons.Default.SkipNext,null,tint=Color.White,modifier=Modifier.size(37.dp))}
    IconButton(onClick=equalizer){Icon(Icons.Default.Equalizer,null,tint=aqua)}
   }
   Spacer(Modifier.weight(1f));Text("PLAYING FROM YOUR DEVICE",color=Color(0xFF647087),fontSize=9.sp,letterSpacing=2.sp,modifier=Modifier.padding(bottom=22.dp))
  }
 }
}
@Composable private fun EqualizerDialog(session:Int,close:()->Unit){
 val eq=remember(session){runCatching{if(session>0)Equalizer(0,session)else null}.getOrNull()}
 DisposableEffect(eq){onDispose{eq?.release()}}
 var preset by remember{mutableStateOf("FLAT")}
 val levels=remember{mutableStateListOf(0f,0f,0f,0f,0f)}
 AlertDialog(onDismissRequest=close,containerColor=Color(0xFF1A1E2D),title={Text("Audio equalizer",color=Color.White,fontWeight=FontWeight.Bold)},text={
  Column{Text("Fine-tune your sound",color=Color(0xFF9BA6BD),fontSize=12.sp);Row(Modifier.fillMaxWidth().padding(vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)){
   listOf("FLAT","BASS","VOCAL","TREBLE").forEach{label->Text(label,color=if(preset==label)bg else Color.White,fontSize=9.sp,fontWeight=FontWeight.Bold,modifier=Modifier.clip(RoundedCornerShape(18.dp)).background(if(preset==label)aqua else Color.White.copy(.08f)).clickable{preset=label;val v=when(label){"BASS"->listOf(7f,5f,1f,-1f,-2f);"VOCAL"->listOf(-2f,1f,5f,4f,1f);"TREBLE"->listOf(-2f,-1f,1f,5f,7f);else->List(5){0f}};v.forEachIndexed{i,n->levels[i]=n};applyEq(eq,levels)}.padding(horizontal=7.dp,vertical=8.dp))}
  }
  levels.forEachIndexed{i,v->Row(verticalAlignment=Alignment.CenterVertically){Text(listOf("60","230","910","3.6k","14k")[i],color=Color(0xFF9BA6BD),fontSize=9.sp,modifier=Modifier.width(34.dp));Slider(value=v,onValueChange={levels[i]=it;preset="CUSTOM";applyEq(eq,levels)},valueRange=-10f..10f,modifier=Modifier.weight(1f));Text("%+.0f".format(v),color=Color.White,fontSize=9.sp,modifier=Modifier.width(30.dp))}}
  Text("Effect availability depends on your phone.",color=Color(0xFF7F8AA1),fontSize=10.sp)
 }},confirmButton={TextButton(onClick=close){Text("DONE",color=aqua)}},dismissButton={TextButton(onClick={levels.indices.forEach{levels[it]=0f};preset="FLAT";applyEq(eq,levels)}){Text("RESET",color=violet)}})
}
private fun applyEq(eq:Equalizer?,values:List<Float>){if(eq==null)return;runCatching{eq.enabled=true;val range=eq.bandLevelRange;for(i in 0 until minOf(eq.numberOfBands.toInt(),values.size)){eq.setBandLevel(i.toShort(),(values[i]*100).toInt().coerceIn(range[0].toInt(),range[1].toInt()).toShort())}}}
private suspend fun scanSongs(context:android.content.Context):List<Song> = withContext(Dispatchers.IO){
 val uri=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;val cols=arrayOf(MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST,MediaStore.Audio.Media.ALBUM,MediaStore.Audio.Media.DURATION,MediaStore.Audio.Media.IS_MUSIC);val out=mutableListOf<Song>()
 runCatching{context.contentResolver.query(uri,cols,"${MediaStore.Audio.Media.IS_MUSIC} != 0",null,MediaStore.Audio.Media.TITLE+" COLLATE NOCASE ASC")?.use{c->while(c.moveToNext()){val id=c.getLong(c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID));out+=Song(id,c.getString(c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE))?:"Unknown title",c.getString(c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST))?:"Unknown artist",c.getString(c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM))?:"Unknown album",c.getLong(c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)),ContentUris.withAppendedId(uri,id))}}}
 out
}
private fun clock(ms:Long):String{val s=ms.coerceAtLeast(0)/1000;return "%d:%02d".format(s/60,s%60)}
