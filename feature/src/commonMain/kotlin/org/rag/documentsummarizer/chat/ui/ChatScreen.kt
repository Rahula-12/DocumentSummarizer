package org.rag.documentsummarizer.chat.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import documentsummarizer.feature.generated.resources.Res
import documentsummarizer.feature.generated.resources.ic_chevron_left
import documentsummarizer.feature.generated.resources.ic_document
import documentsummarizer.feature.generated.resources.ic_more_horizontal
import documentsummarizer.feature.generated.resources.ic_send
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

// ── Dummy data ───────────────────────────────────────────────────────────────

private sealed interface ChatMessage {
    data class User(val text: String, val time: String, val initial: Char) : ChatMessage
    data class Bot(val text: String, val time: String, val isTyping: Boolean = false) : ChatMessage
}

private val dummyMessages: List<ChatMessage> = listOf(
    ChatMessage.User(
        text    = "What does CAP theorem mean in this doc?",
        time    = "2:14 PM",
        initial = 'R'
    ),
    ChatMessage.Bot(
        text = "CAP theorem, as explained on page 12, states that a distributed system can guarantee only two of three properties simultaneously:\n\n**Consistency** — every read returns the latest write.\n**Availability** — every request gets a response.\n**Partition tolerance** — the system keeps running despite network splits.",
        time = "2:14 PM"
    ),
    ChatMessage.User(
        text    = "Give me an example of a CP system from the doc",
        time    = "2:15 PM",
        initial = 'R'
    ),
    ChatMessage.Bot(
        text    = "",
        time    = "",
        isTyping = true
    ),
)

private val suggestionChips = listOf("Summarize this doc", "Key takeaways", "Explain trade-offs")

// ── Screen ───────────────────────────────────────────────────────────────────

@Composable
fun ChatScreen(chatViewModel: ChatViewModel,modifier: Modifier = Modifier,onBackPressed:()->Unit={}) {
    val listState = rememberLazyListState()

    Scaffold(
        containerColor = Background,
        topBar = { ChatTopBar(onBackPressed) },
        bottomBar = { ChatInputBar() }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Document status card
            DocumentStatusCard()

            // Message list
            LazyColumn(
                state   = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding    = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(dummyMessages) { message ->
                    when (message) {
                        is ChatMessage.User -> UserBubble(message)
                        is ChatMessage.Bot  -> if (message.isTyping) TypingIndicator() else BotBubble(message)
                    }
                }
            }

            // Suggestion chips
            SuggestionChipsRow()
        }
    }
}

// ── Top bar ──────────────────────────────────────────────────────────────────

@Composable
private fun ChatTopBar(onBackPressed: () -> Unit={}) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Surface)
                .padding(start = 8.dp, end=8.dp, bottom = 10.dp,top= topBarPaddingTop),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Back button
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clickable{
                        onBackPressed()
                    }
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
                    text = "System Design Interview.pdf",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Llama 3.2 · 42 pages",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }

            // More menu
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(Res.drawable.ic_more_horizontal),
                    contentDescription = "More",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        HorizontalDivider(color = Border, thickness = 0.5.dp)
    }
}

// ── Document status card ─────────────────────────────────────────────────────

@Composable
private fun DocumentStatusCard() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Surface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Lavender),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(Res.drawable.ic_document),
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "System Design Interview.pdf",
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Indexed · Ready to answer questions",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Lavender)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = "42 pg",
                color = PurplePrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

// ── Chat bubbles ─────────────────────────────────────────────────────────────

@Composable
private fun UserBubble(message: ChatMessage.User) {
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
                Text(text = message.text, color = Color.White, fontSize = 15.sp)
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
                    text = message.initial.toString(),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(text = message.time, color = TextSecondary, fontSize = 11.sp)
    }
}

@Composable
private fun BotBubble(message: ChatMessage.Bot) {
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
            // "DocMind · Llama 3.2" label
            Text(
                text = "DocMind · Llama 3.2",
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
                        // Left accent line
                        drawLine(
                            color = PurplePrimary,
                            start = Offset(0f, 0f),
                            end   = Offset(0f, size.height),
                            strokeWidth = 3.dp.toPx()
                        )
                    }
                    .clip(RoundedCornerShape(topStart = 0.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp))
                    .background(Surface)
                    .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 12.dp)
            ) {
                // Simple rich-text-like rendering — parse **bold** manually
                BotMessageText(text = message.text)
            }

            Spacer(Modifier.height(4.dp))
            Text(text = message.time, color = TextSecondary, fontSize = 11.sp)
        }
    }
}

/** Very simple renderer that turns `**word**` into bold spans. */
@Composable
private fun BotMessageText(text: String) {
    // Split on double-newlines to get paragraphs / bullet lines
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

@Composable
private fun SuggestionChipsRow() {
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
            ) {
                Text(text = chip, color = PurplePrimary, fontSize = 13.sp)
            }
        }
    }
}

// ── Input bar ─────────────────────────────────────────────────────────────────

@Composable
private fun ChatInputBar() {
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
                value          = "",
                onValueChange  = {},
                modifier       = Modifier.weight(1f),
                placeholder    = {
                    Text(
                        text  = "Ask anything about this document...",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                },
                shape  = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Border,
                    focusedBorderColor   = PurplePrimary,
                    unfocusedContainerColor = Background,
                    focusedContainerColor   = Background
                ),
                singleLine = true
            )
            // Send button
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PurplePrimary),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(Res.drawable.ic_send),
                    contentDescription = "Send",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
