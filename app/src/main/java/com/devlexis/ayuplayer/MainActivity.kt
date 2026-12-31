package com.devlexis.ayuplayer

import android.Manifest
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem as ExoItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class LocalMedia(val id: Long, val title: String, val artist: String, val uri: android.net.Uri, val duration: Long, val video: Boolean)

class MainActivity : ComponentActivity() {
    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        requestMediaAccess()
        setContent { AyuPlayerTheme { PlayerHome(::requestMediaAccess) } }
    }
    private fun requestMediaAccess() {
        val list = if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.READ_MEDIA_VIDEO) else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        if (list.any { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }) permissions.launch(list)
    }
}

@Composable
private fun AyuPlayerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFFB9A8FF), secondary = Color(0xFF76DDE8), background = Color(0xFF090B13), surface = Color(0xFF171B29)), content = content)
}

@Composable
private fun PlayerHome(requestPermissions: () -> Unit) {
    val context = LocalContext.current
    var videoMode by remember { mutableStateOf(false) }
    var media by remember { mutableStateOf<List<LocalMedia>>(emptyList()) }
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var selected by remember { mutableStateOf<LocalMedia?>(null) }
    var playing by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(1L) }
    var shuffle by remember { mutableStateOf(false) }
    var repeat by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    val player = controller

    DisposableEffect(context) {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({ runCatching { controller = future.get() } }, MoreExecutors.directExecutor())
        onDispose { MediaController.releaseFuture(future) }
    }
    LaunchedEffect(videoMode) {
        loading = true
        media = withContext(Dispatchers.IO) { scanMedia(context, videoMode) }
        loading = false
    }
    LaunchedEffect(player) {
        val p = player ?: return@LaunchedEffect
        while (true) {
            playing = p.isPlaying
            position = p.currentPosition.coerceAtLeast(0L)
            duration = p.duration.takeIf { it > 0 } ?: 1L
            kotlinx.coroutines.delay(350)
        }
    }
    fun play(item: LocalMedia) {
        val p = controller ?: return
        selected = item
        p.setMediaItem(ExoItem.fromUri(item.uri))
        p.prepare()
        p.play()
    }
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF090B13), Color(0xFF172039), Color(0xFF090B13))))) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 18.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassButton(onClick = {
                    if (videoMode) controller?.pause()
                    videoMode = !videoMode
                }) {
                    Icon(if (videoMode) Icons.Default.Headphones else Icons.Default.Movie, null, tint = Color.White)
                    Spacer(Modifier.width(7.dp))
                    Text(if (videoMode) "AUDIO MODE" else "VIDEO MODE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                Text("AYU PLAYER", color = Color(0xFFBEB4FF), fontWeight = FontWeight.ExtraBold, letterSpacing = 2.sp)
            }
            AnimatedContent(videoMode, label = "mode") { isVideo ->
                Column(Modifier.fillMaxSize()) {
                    Text(if (isVideo) "Your local cinema" else "Your soundspace", color = Color(0xFF9BA7C3), fontSize = 12.sp)
                    Text(if (isVideo) "Video library" else "Audio library", fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp, bottom = 14.dp))
                    if (loading) Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    else if (media.isEmpty()) Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(if (isVideo) Icons.Default.Movie else Icons.Default.Headphones, null, tint = Color(0xFF9B8BFF), modifier = Modifier.size(44.dp))
                            Text(if (isVideo) "No videos found" else "No audio found", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
                            Text("Allow media access and add files to your device.", color = Color.LightGray, fontSize = 12.sp)
                            TextButton(onClick = requestPermissions) { Text("Grant access") }
                        }
                    } else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        items(media, key = { it.id }) { item ->
                            GlassSurface(Modifier.fillMaxWidth().clickable { play(item) }) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(if (item.video) Icons.Default.Movie else Icons.Default.Headphones, null, tint = Color(0xFFB9A8FF), modifier = Modifier.size(28.dp))
                                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                        Text(item.title, maxLines = 1, fontWeight = FontWeight.SemiBold)
                                        Text(if (item.video) "VIDEO  ·  ${clock(item.duration)}" else "${item.artist}  ·  ${clock(item.duration)}", color = Color(0xFF9CA7BF), fontSize = 11.sp)
                                    }
                                    Text("PLAY", color = Color(0xFFB9A8FF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    if (selected != null && selected?.video == isVideo) {
                        GlassSurface(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                            Column(Modifier.padding(14.dp)) {
                                Text("NOW PLAYING", color = Color(0xFF9CA7BF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(selected?.title.orEmpty(), fontWeight = FontWeight.Bold, maxLines = 1)
                                Slider(value = position.toFloat().coerceIn(0f, duration.toFloat()), onValueChange = { controller?.seekTo(it.toLong()) }, valueRange = 0f..duration.toFloat())
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(clock(position), fontSize = 10.sp, color = Color.LightGray)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        TextButton(onClick = { shuffle = !shuffle; controller?.shuffleModeEnabled = shuffle }) { Text(if (shuffle) "SHUFFLE ON" else "SHUFFLE") }
                                        TextButton(onClick = { repeat = !repeat; controller?.repeatMode = if (repeat) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF }) { Text(if (repeat) "REPEAT ON" else "REPEAT") }
                                        GlassButton(onClick = { if (controller?.isPlaying == true) controller?.pause() else controller?.play() }) {
                                            Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassSurface(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(modifier, shape = RoundedCornerShape(22.dp), color = Color(0xB91B2132), border = androidx.compose.foundation.BorderStroke(1.dp, Brush.linearGradient(listOf(Color.White.copy(.27f), Color.White.copy(.04f))))) { content() }
}

@Composable
private fun GlassButton(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    val scale by androidx.compose.animation.core.animateFloatAsState(if (pressed) .93f else 1f, spring(), label = "press")
    Row(Modifier.scale(scale).background(Color(0x88353B55), RoundedCornerShape(50)).border(1.dp, Color.White.copy(.18f), RoundedCornerShape(50)).clickable { pressed = true; onClick(); pressed = false }.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, content = content)
}

private suspend fun scanMedia(context: android.content.Context, video: Boolean): List<LocalMedia> = withContext(Dispatchers.IO) {
    val collection = if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
    val projection = if (video) arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.TITLE, MediaStore.Video.Media.DURATION) else arrayOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.DURATION)
    val list = mutableListOf<LocalMedia>()
    try {
        context.contentResolver.query(collection, projection, null, null, MediaStore.MediaColumns.DATE_ADDED + " DESC")?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val titleCol = cursor.getColumnIndex(MediaStore.MediaColumns.TITLE)
            val durationCol = cursor.getColumnIndex(MediaStore.MediaColumns.DURATION)
            val artistCol = if (video) -1 else cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                list += LocalMedia(id, cursor.getString(titleCol) ?: "Untitled", if (artistCol >= 0) cursor.getString(artistCol) ?: "Unknown artist" else "Video", android.content.ContentUris.withAppendedId(collection, id), cursor.getLong(durationCol), video)
            }
        }
    } catch (_: SecurityException) { }
    list
}
private fun clock(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(total / 60, total % 60)
}
