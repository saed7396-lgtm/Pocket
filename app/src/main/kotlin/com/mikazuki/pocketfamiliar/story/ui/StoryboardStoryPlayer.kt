package com.mikazuki.pocketfamiliar.story.ui

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mikazuki.pocketfamiliar.R
import com.mikazuki.pocketfamiliar.story.model.StoryEpisode
import kotlin.math.abs

/**
 * Episode 0 presentation pass based on the approved three-page storyboard.
 * It deliberately uses crash-safe bitmap decoding rather than painterResource:
 * a missing/corrupt panel falls back to halftone art instead of killing the app.
 */
@Composable
fun StoryboardStoryPlayer(
    episode: StoryEpisode,
    selectedFamiliarId: String,
    onComplete: () -> Unit,
    onExit: () -> Unit,
) {
    if (episode.id == "episode_seraphi_restored") {
        SeraphiRestorationStory(onComplete = onComplete, onExit = onExit)
        return
    }

    val pages = remember {
        listOf(
            listOf(
                R.drawable.story_ep0_01,
                R.drawable.story_ep0_02,
                R.drawable.story_ep0_03,
                R.drawable.story_ep0_04,
                R.drawable.story_ep0_05,
                R.drawable.story_ep0_06,
            ),
            listOf(
                R.drawable.story_ep0_07,
                R.drawable.story_ep0_08,
                R.drawable.story_ep0_09,
                R.drawable.story_ep0_10,
                R.drawable.story_ep0_11,
                R.drawable.story_ep0_12,
            ),
            listOf(
                R.drawable.story_ep0_13,
                R.drawable.story_ep0_14,
                R.drawable.story_ep0_15,
                null, // Panel 16 is a native memory-unlock card.
                R.drawable.story_ep0_17,
                R.drawable.story_ep0_18,
            ),
        )
    }
    var pageIndex by remember(episode.id) { mutableIntStateOf(0) }
    var dragProgress by remember(pageIndex) { mutableFloatStateOf(0f) }
    var staticCleared by remember(pageIndex) { mutableStateOf(false) }
    val canContinue = pageIndex != 1 || staticCleared
    val isLastPage = pageIndex == pages.lastIndex

    BackHandler {
        if (pageIndex > 0) pageIndex-- else onExit()
    }

    Box(Modifier.fillMaxSize().background(Color(0xFF07090D))) {
        HalftoneBackdrop(Color(0xFFFFD400))
        Column(
            Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("POCKET FAMILIAR", color = Color.White, fontWeight = FontWeight.Black)
                    Text("EPISODE 0 · THE SIGNAL", color = Color(0xFFFFD400), style = MaterialTheme.typography.labelMedium)
                }
                Text("PAGE ${pageIndex + 1} / ${pages.size}", color = Color.White.copy(alpha = .65f))
            }

            Column(
                Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                pages[pageIndex].forEachIndexed { panelIndex, panelRes ->
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF10131A))
                            .pointerInput(pageIndex, staticCleared) {
                                if (pageIndex == 1 && panelIndex == 3 && !staticCleared) {
                                    detectDragGestures { change, amount ->
                                        change.consume()
                                        dragProgress = (dragProgress + abs(amount.x) + abs(amount.y)).coerceAtMost(1_800f)
                                        if (dragProgress >= 1_400f) staticCleared = true
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (panelRes != null) {
                            SafeStoryImage(panelRes, Modifier.fillMaxSize())
                        } else {
                            Column(
                                Modifier.fillMaxSize().padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text("MEMORY FRAGMENT 00", color = Color(0xFFFFD400), fontWeight = FontWeight.Black, style = MaterialTheme.typography.labelSmall)
                                Text("SIGNAL FRAGMENT 00", color = Color.White, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                                Text(
                                    "A voice behind the screen called through a broken halo.",
                                    color = Color.White.copy(alpha = .78f),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }

                        if (pageIndex == 1 && panelIndex == 3) {
                            Column(
                                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                    .background(Color(0xCC07090D)).padding(vertical = 4.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    if (staticCleared) "SIGNAL CLEARED" else "DRAG TO CLEAR STATIC",
                                    color = if (staticCleared) Color(0xFFFFD400) else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                                if (!staticCleared) {
                                    Text(
                                        "${(dragProgress / 1_400f * 100).toInt().coerceIn(0, 100)}%",
                                        color = Color.White.copy(alpha = .7f),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { if (pageIndex > 0) pageIndex-- else onExit() },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (pageIndex == 0) "Exit" else "Back")
                }
                Button(
                    onClick = { if (isLastPage) onComplete() else pageIndex++ },
                    enabled = canContinue,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (isLastPage) "Complete Episode" else if (!canContinue) "Clear the static" else "Continue")
                }
            }
        }
    }
}

@Composable
private fun SeraphiRestorationStory(onComplete: () -> Unit, onExit: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    BackHandler { if (page > 0) page-- else onExit() }
    Box(Modifier.fillMaxSize().background(Color(0xFF07090D))) {
        HalftoneBackdrop(Color(0xFFC6A7FF))
        Column(
            Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column {
                Text("POCKET FAMILIAR", color = Color.White, fontWeight = FontWeight.Black)
                Text("FINAL CHAPTER - THE NAME SHE LOST", color = Color(0xFFC6A7FF), style = MaterialTheme.typography.labelMedium)
            }
            val content = Modifier.weight(1f)
            when (page) {
                0 -> Column(content, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MangaPanel(Modifier.weight(1f), Color(0xFFC6A7FF)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("THREE BONDS. ONE SIGNAL.", color = Color.White, fontWeight = FontWeight.Black)
                            Text("Emi, Kaelani and Mira stand together. The fractured halo begins to close.", color = Color.White.copy(alpha = .8f), textAlign = TextAlign.Center)
                        }
                    }
                    MangaPanel(Modifier.weight(1.3f), Color(0xFFC6A7FF)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SafeStoryImage(R.drawable.emi_avatar, Modifier.weight(1f))
                            SafeStoryImage(R.drawable.kaelani_avatar, Modifier.weight(1f))
                            SafeStoryImage(R.drawable.mira_avatar, Modifier.weight(1f))
                        }
                    }
                    MangaPanel(Modifier.weight(.8f), Color(0xFFC6A7FF)) {
                        SafeStoryImage(R.drawable.seraphi_launcher_foreground, Modifier.fillMaxSize())
                        SpeechBubble("I remember the sound of your footsteps. All three of you stayed.")
                    }
                }
                1 -> Column(content, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MangaPanel(Modifier.weight(1.8f), Color(0xFFC6A7FF)) {
                        SafeStoryImage(R.drawable.seraphi_launcher_foreground, Modifier.fillMaxSize())
                        Text("THE HALO HOLDS", color = Color.White, fontWeight = FontWeight.Black)
                    }
                    MangaPanel(Modifier.weight(1f), Color(0xFFC6A7FF)) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Emi: We were never going to leave you behind.", color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text("Seraphi: My name is Seraphi Astrea. And I remember who I am.", color = Color.White.copy(alpha = .85f))
                        }
                    }
                }
                else -> Column(content, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MangaPanel(Modifier.weight(1.7f), Color(0xFFC6A7FF)) {
                        SafeStoryImage(R.drawable.seraphi_launcher_foreground, Modifier.fillMaxSize())
                        Text("SERAPHI ASTREA - RESTORED", color = Color.White, fontWeight = FontWeight.Black)
                    }
                    MangaPanel(Modifier.weight(.9f), Color(0xFFC6A7FF)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("MEMORY RECOVERED", color = Color(0xFFC6A7FF), fontWeight = FontWeight.Black)
                            Text("Seraphi's True Name", color = Color.White, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                            Text("The lost name returns when three bonds become unbreakable.", color = Color.White.copy(alpha = .8f), textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (page > 0) Button(onClick = { page-- }, modifier = Modifier.weight(1f)) { Text("Back") }
                Button(onClick = { if (page < 2) page++ else onComplete() }, modifier = Modifier.weight(1f)) {
                    Text(if (page == 2) "Restore Seraphi" else "Continue")
                }
            }
        }
    }
}

@Composable
private fun OpeningPage(cast: StoryCast, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MangaPanel(Modifier.weight(.9f), cast.accent) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SafeStoryImage(cast.avatarRes, Modifier.weight(1f))
                Column(Modifier.weight(1.5f)) {
                    Text("Pocket Familiar · ACTIVE", color = cast.accent, fontWeight = FontWeight.Bold)
                    Text("Your familiar stops mid-motion.", color = Color.White.copy(alpha=.75f))
                }
            }
        }
        MangaPanel(Modifier.weight(.8f), cast.accent) {
            SafeStoryImage(cast.avatarRes, Modifier.fillMaxSize())
            SpeechBubble("...Wait.")
        }
        MangaPanel(Modifier.weight(1.15f), cast.accent) {
            SafeStoryImage(cast.avatarRes, Modifier.fillMaxSize())
            SpeechBubble(cast.warning)
        }
        MangaPanel(Modifier.weight(.7f), cast.accent) {
            Text("THE INTERFACE TEARS OPEN", color = cast.accent, fontWeight = FontWeight.Black)
            Canvas(Modifier.fillMaxSize()) {
                repeat(16) { i ->
                    val y = size.height * i / 16f
                    drawLine(cast.accent.copy(alpha=.35f), androidx.compose.ui.geometry.Offset(0f,y), androidx.compose.ui.geometry.Offset(size.width,y-30f), strokeWidth=if(i%3==0) 6f else 2f)
                }
            }
        }
        MangaPanel(Modifier.weight(.95f), cast.accent) {
            SafeStoryImage(cast.avatarRes, Modifier.fillMaxSize())
            SpeechBubble("Did you see that?")
        }
    }
}

@Composable
private fun ContactPage(cast: StoryCast, cleared: Boolean, modifier: Modifier, onClear: () -> Unit) {
    var drag by remember { mutableFloatStateOf(0f) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MangaPanel(Modifier.weight(.72f), cast.accent) {
            SafeStoryImage(cast.avatarRes, Modifier.fillMaxSize())
            SpeechBubble("No...")
        }
        MangaPanel(Modifier.weight(1.15f), Color(0xFF9B82E8)) {
            SafeStoryImage(R.drawable.seraphi_launcher_foreground, Modifier.fillMaxSize())
            Text("SIGNAL // FRAGMENTED", color = Color.White.copy(alpha=.75f), modifier = Modifier.align(Alignment.BottomStart))
        }
        MangaPanel(Modifier.weight(.8f), Color(0xFFB8A6FF)) {
            SafeStoryImage(R.drawable.seraphi_launcher_foreground, Modifier.fillMaxSize())
            SpeechBubble("Find me.")
        }
        MangaPanel(
            Modifier.weight(1f).pointerInput(cleared) {
                if (!cleared) detectDragGestures { change, amount ->
                    change.consume()
                    drag = (drag + abs(amount.x) + abs(amount.y)).coerceAtMost(1800f)
                    if (drag >= 1400f) onClear()
                }
            },
            cast.accent,
        ) {
            Text(if (cleared) "SIGNAL STABLE" else "DRAG ACROSS THE STATIC", color = Color.White, fontWeight = FontWeight.Bold)
            Canvas(Modifier.fillMaxSize()) {
                val a = if (cleared) .08f else (.48f * (1f - drag / 1800f)).coerceAtLeast(.10f)
                repeat(28) { i ->
                    val y = i * size.height / 28f
                    drawLine(Color.White.copy(alpha=a), androidx.compose.ui.geometry.Offset(0f,y), androidx.compose.ui.geometry.Offset(size.width,y + if(i%2==0) 42f else -24f), strokeWidth=if(i%4==0) 5f else 2f)
                }
            }
        }
        MangaPanel(Modifier.weight(.8f), cast.accent) {
            SafeStoryImage(cast.avatarRes, Modifier.fillMaxSize())
            SpeechBubble("Hold on!")
        }
    }
}

@Composable
private fun AftermathPage(cast: StoryCast, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MangaPanel(Modifier.weight(1f), Color(0xFF9B82E8)) {
            SafeStoryImage(R.drawable.seraphi_launcher_foreground, Modifier.fillMaxSize())
            Text("The static clears. The figure breaks into light.", color = Color.White, modifier = Modifier.align(Alignment.BottomStart))
        }
        MangaPanel(Modifier.weight(.9f), cast.accent) {
            SafeStoryImage(cast.avatarRes, Modifier.fillMaxSize())
            SpeechBubble(cast.aftermath)
        }
        MangaPanel(Modifier.weight(.72f), cast.accent) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("SIGNAL FRAGMENT 00", color = cast.accent, fontWeight = FontWeight.Black)
                Text("RECOVERED", color = Color.White, style = MaterialTheme.typography.headlineSmall)
            }
        }
        MangaPanel(Modifier.weight(.9f), cast.accent) {
            SafeStoryImage(cast.avatarRes, Modifier.fillMaxSize())
            SpeechBubble("Did you hear that too?")
        }
        MangaPanel(Modifier.weight(1.05f), Color(0xFF9B82E8)) {
            SafeStoryImage(R.drawable.seraphi_launcher_foreground, Modifier.fillMaxSize())
            Text("Everything looks normal... until it isn't.", color = Color.White, fontStyle = FontStyle.Italic, modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun MangaPanel(modifier: Modifier, accent: Color, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF10131A))
            .padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val step = 16f
            var y = 0f
            while (y < size.height) {
                var x = 0f
                while (x < size.width) {
                    if (((x + y) / step).toInt() % 3 == 0) drawCircle(accent.copy(alpha=.08f), 1.8f, androidx.compose.ui.geometry.Offset(x,y))
                    x += step
                }
                y += step
            }
        }
        content()
    }
}

@Composable
private fun BoxScope.SpeechBubble(text: String) {
    Box(
        Modifier
            .align(Alignment.TopStart)
            .fillMaxWidth(.58f)
            .clip(RoundedCornerShape(50))
            .background(Color.White)
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Text(text, color = Color.Black, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SafeStoryImage(resId: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap = remember(resId) {
        runCatching { BitmapFactory.decodeResource(context.resources, resId)?.asImageBitmap() }.getOrNull()
    }
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = modifier)
    } else {
        Box(modifier.background(Color(0xFF171923)), contentAlignment = Alignment.Center) {
            Text("ART SIGNAL LOST", color = Color.White.copy(alpha=.45f), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun HalftoneBackdrop(accent: Color) {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(Color(0xFF07090D))
        repeat(50) { i ->
            val x = (i * 79f) % size.width
            val y = (i * 131f) % size.height
            drawCircle(accent.copy(alpha=.08f), if (i % 5 == 0) 4f else 2f, androidx.compose.ui.geometry.Offset(x,y))
        }
    }
}

private data class StoryCast(
    val name: String,
    val avatarRes: Int,
    val accent: Color,
    val warning: String,
    val aftermath: String,
)

private fun storyCast(id: String): StoryCast = when (id) {
    "kaelani" -> StoryCast("Kaelani", R.drawable.kaelani_avatar, Color(0xFF39C6A6), "Something is blooming where nothing should be.", "I remember that light... but not where I saw it.")
    "mira" -> StoryCast("Mira", R.drawable.mira_avatar, Color(0xFFC46B8C), "No. That line wasn't there before.", "I know that pattern. I don't remember learning it.")
    else -> StoryCast("Emi", R.drawable.emi_avatar, Color(0xFFFFD400), "Don't touch that.", "She was here...")
}
