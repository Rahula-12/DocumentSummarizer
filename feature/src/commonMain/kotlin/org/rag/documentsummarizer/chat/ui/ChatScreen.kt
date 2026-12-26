package org.rag.documentsummarizer.chat.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import documentsummarizer.feature.generated.resources.Res
import documentsummarizer.feature.generated.resources.ic_chevron_left
import documentsummarizer.feature.generated.resources.ic_document
import documentsummarizer.feature.generated.resources.ic_more_horizontal
import documentsummarizer.feature.generated.resources.ic_send
import kotlinx.coroutines.flow.merge
import org.jetbrains.compose.resources.painterResource
import org.rag.documentsummarizer.topBarPaddingTop
import theme.Background
import theme.Border
import theme.Lavender
import theme.LavenderLight
import theme.PurplePrimary
import theme.Surface
import theme.TextPrimary
import theme.TextSecondary

@Composable
fun ChatScreen(
    ragViewModel: RagViewModel,
    modifier: Modifier = Modifier,
    onBackPressed: () -> Unit = {},
    onMenuItemSelected:(Int)->Unit={}
) {
    val listState = rememberLazyListState()
    val messages by ragViewModel.messages.collectAsState()
    val isGenerating by ragViewModel.isGenerating.collectAsState()
    val streamingText by ragViewModel.streamingText.collectAsState()
    val error by ragViewModel.error.collectAsState()
    val chunkCount by ragViewModel.chunkCount.collectAsState()
    val isReindexing by ragViewModel.isReindexing.collectAsState()
    val isModelReady by ragViewModel.isModelReady.collectAsState()

    val inputText = remember { mutableStateOf("") }

    // Blocked means the user shouldn't type yet
    val inputBlocked = !isModelReady || isGenerating

    // Auto-scroll to the bottom whenever messages or streaming text changes
    val itemCount = messages.size + if (isGenerating) 1 else 0
    LaunchedEffect(itemCount, streamingText) {
        if (itemCount > 0) listState.animateScrollToItem(itemCount - 1)
    }

    Scaffold(
        containerColor = Background,
        topBar = { ChatTopBar(onBackPressed,onMenuItemSelected) },
        bottomBar = { ChatInputBar(inputText, ragViewModel, inputBlocked) }
    ) { innerPadding ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Document status card
                DocumentStatusCard(
                    chunkCount = if (isReindexing) -1 else chunkCount,
                    isReindexing = isReindexing,
                    onReindexClick = { ragViewModel.reindexDocument() }
                )

                // Message list
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(messages) { message ->
                        when (message.role) {
                            "user" -> UserBubble(message.content, message.createdAt)
                            "bot" -> BotBubble(message.content, message.createdAt)
                            else -> Spacer(Modifier.height(0.dp))
                        }
                    }
                    // Show streaming response while generating:
                    // - blank streamingText → three-dot typing indicator
                    // - non-blank streamingText → live bubble that grows token by token
                    if (isGenerating) {
                        if (streamingText.isBlank()) {
                            item { TypingIndicator() }
                        } else {
                            item {
                                BotBubble(streamingText, System.currentTimeMillis(), isTyping = false)
                            }
                        }
                    }
                }

                // Show error if any
                val currentError = error
                if (currentError != null) {
                    ErrorMessage(currentError)
                }

                // Suggestion chips — hidden while model is loading
                if (isModelReady) {
                    SuggestionChipsRow(ragViewModel)
                }
            }

            // Model loading overlay — blocks all interaction until ready
            if (!isModelReady) {
                ModelLoadingOverlay(loadFailed = error != null)
            }
        }
    }
}

// ── Model loading overlay ─────────────────────────────────────────────────────

@Composable
private fun ModelLoadingOverlay(loadFailed: Boolean = false) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background.copy(alpha = 0.92f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            if (loadFailed) {
                Text(
                    text = "⚠️",
                    fontSize = 40.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Model failed to load",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Go to Settings and make sure the model path points to a valid .gguf file in your Downloads folder.",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.size(52.dp),
                    color = PurplePrimary,
                    strokeWidth = 3.dp,
                    strokeCap = StrokeCap.Round
                )
                Text(
                    text = "Loading model…",
                    color = TextPrimary.copy(alpha = alpha),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Please wait while the AI model initialises",
                    color = TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// ── Top bar ──────────────────────────────────────────────────────────────────

@Composable
private fun ChatTopBar(onBackPressed: () -> Unit = {},onMenuItemSelected: (Int) -> Unit={}) {
    val isMenuShown = rememberSaveable {
        mutableStateOf(false)
    }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Surface)
                .padding(start = 8.dp, end = 8.dp, bottom = 10.dp, top = topBarPaddingTop),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Back button
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clickable { onBackPressed() }
                    .clip(CircleShape)
                    .background(LavenderLight),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(Res.drawable.ic_chevron_left),
                    contentDescription = "Back",
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Document Chat",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "DocMind · Local LLM",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }

            // More menu
            Box(
                modifier = Modifier
                    .wrapContentSize()
                    .background(Surface),
                contentAlignment = Alignment.Center
            ) {
                    Image(
                        painter = painterResource(Res.drawable.ic_more_horizontal),
                        contentDescription = "More",
                        modifier = Modifier.size(20.dp).clickable{
                            isMenuShown.value=!isMenuShown.value
                        }
                    )
                DropdownMenu(
                    expanded = isMenuShown.value,
                    onDismissRequest = { isMenuShown.value = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Home") },
                        onClick = {
                            onMenuItemSelected(0)
                            isMenuShown.value = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Settings") },
                        onClick = {
                            onMenuItemSelected(1)
                            isMenuShown.value = false
                        }
                    )
                }
            }
        }
        HorizontalDivider(color = Border, thickness = 0.5.dp)
    }
}

// ── Document status card ─────────────────────────────────────────────────────

/**
 * chunkCount:
 *  -1 = still loading from DB
 *   0 = document row exists but no chunks — was never indexed / indexing failed
 *  >0 = indexed and ready
 */
@Composable
private fun DocumentStatusCard(
    chunkCount: Int = -1,
    isReindexing: Boolean = false,
    onReindexClick: () -> Unit = {}
) {
    val notIndexed = chunkCount == 0
    val loading = chunkCount < 0

    val bgColor = when {
        notIndexed -> Color(0xFFFFF0F0)
        else -> Surface
    }
    val title = when {
        isReindexing -> "Indexing…"
        loading -> "Loading…"
        notIndexed -> "Not Indexed"
        else -> "Document Loaded"
    }
    val subtitle = when {
        isReindexing -> "Processing document, please wait…"
        loading -> "Checking document…"
        notIndexed -> "This document was not indexed. Tap Re-index to fix."
        else -> "Ready to answer questions ($chunkCount chunks)"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (notIndexed) Color(0xFFFFDDDD) else Lavender),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(Res.drawable.ic_document),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    colorFilter = if (notIndexed)
                        androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFFCC3333))
                    else null
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (notIndexed) Color(0xFFCC3333) else TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    color = if (notIndexed) Color(0xFFCC3333).copy(alpha = 0.8f) else TextSecondary,
                    fontSize = 12.sp
                )
            }
            if (!notIndexed) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Lavender)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (loading || isReindexing) "…" else "RAG",
                        color = PurplePrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        // Re-index button shown only when chunks = 0
        if (notIndexed && !isReindexing) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFCC3333))
                    .clickable { onReindexClick() }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Re-index Document",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ── Chat bubbles ─────────────────────────────────────────────────────────────

@Composable
private fun UserBubble(text: String, time: Long) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 280.dp)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 4.dp))
                    .background(PurplePrimary)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(text = text, color = Color.White, fontSize = 15.sp)
            }
            // Avatar initial
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(PurplePrimary),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "U",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(text = formatTime(time), color = TextSecondary, fontSize = 11.sp)
    }
}

@Composable
private fun BotBubble(text: String, time: Long, isTyping: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Bot avatar
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(PurplePrimary),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "✦", color = Color.White, fontSize = 14.sp)
        }

        Column(modifier = Modifier.weight(1f)) {
            // "DocMind" label
            Text(
                text = "DocMind",
                color = PurplePrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))

            // Bubble with left accent border
            Box(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .drawBehind {
                        drawLine(
                            color = PurplePrimary,
                            start = Offset(0f, 0f),
                            end = Offset(0f, size.height),
                            strokeWidth = 3.dp.toPx()
                        )
                    }
                    .clip(RoundedCornerShape(topStart = 0.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
                    .background(Surface)
                    .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 12.dp)
            ) {
                if (isTyping) {
                    TypingIndicator()
                } else {
                    BotMessageText(text = text)
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(text = formatTime(time), color = TextSecondary, fontSize = 11.sp)
        }
    }
}

/** Very simple renderer that turns `**word**` into bold spans. */
@Composable
private fun BotMessageText(text: String) {
    val lines = text.split("\n")
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        lines.forEach { line ->
            if (line.isBlank()) {
                Spacer(Modifier.height(2.dp))
            } else {
                val boldRegex = Regex("""\*\*(.+?)\*\*""")
                val fullLine = buildString {
                    var last = 0
                    boldRegex.findAll(line).forEach { match ->
                        append(line.substring(last, match.range.first))
                        append(match.groupValues[1])   // strip the **
                        last = match.range.last + 1
                    }
                    append(line.substring(last))
                }
                Text(
                    text = fullLine,
                    color = TextPrimary,
                    fontSize = 14.sp
                )
            }
        }
    }
}

// ── Typing indicator ──────────────────────────────────────────────────────────

@Composable
private fun TypingIndicator() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(PurplePrimary),
            contentAlignment = Alignment.Center
        ) {
            Text(text = "✦", color = Color.White, fontSize = 14.sp)
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(topStart = 0.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
                .background(Surface)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(TextSecondary)
                    )
                }
            }
        }
    }
}

// ── Suggestion chips ─────────────────────────────────────────────────────────

private val suggestionChips = listOf("Summarize this doc", "Key takeaways", "Explain trade-offs")

@Composable
private fun SuggestionChipsRow(ragViewModel: RagViewModel) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(suggestionChips) { chip ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50.dp))
                    .background(Surface)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .fillMaxWidth()
                    .clickable { ragViewModel.sendQuery(chip) }
            ) {
                Text(text = chip, color = PurplePrimary, fontSize = 13.sp)
            }
        }
    }
}

// ── Error message ────────────────────────────────────────────────────────────

@Composable
private fun ErrorMessage(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Red.copy(alpha = 0.1f))
            .padding(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = message, color = Color.Red, fontSize = 13.sp)
        }
    }
}

// ── Input bar ─────────────────────────────────────────────────────────────────

@Composable
private fun ChatInputBar(
    inputText: androidx.compose.runtime.MutableState<String>,
    ragViewModel: RagViewModel,
    inputBlocked: Boolean   // true while model is loading OR while generating
) {
    val canSend = !inputBlocked && inputText.value.trim().isNotBlank()
    Column {
        HorizontalDivider(color = Border, thickness = 0.5.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Surface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = inputText.value,
                onValueChange = { inputText.value = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        text = "Ask anything about this document...",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                },
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Border,
                    focusedBorderColor = PurplePrimary,
                    unfocusedContainerColor = Background,
                    focusedContainerColor = Background
                ),
                singleLine = true,
                enabled = !inputBlocked
            )
            // Send button
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (canSend) PurplePrimary else PurplePrimary.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = {
                        if (canSend) {
                            val query = inputText.value.trim()
                            inputText.value = ""
                            ragViewModel.sendQuery(query)
                        }
                    },
                    enabled = canSend
                ) {
                    Image(
                        painter = painterResource(Res.drawable.ic_send),
                        contentDescription = "Send",
                        modifier = Modifier.size(20.dp),
                        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White)
                    )
                }
            }
        }
    }
}

// ── Time formatting helper ────────────────────────────────────────────────────

private fun formatTime(epochMillis: Long): String {
    return java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(java.util.Date(epochMillis))
}