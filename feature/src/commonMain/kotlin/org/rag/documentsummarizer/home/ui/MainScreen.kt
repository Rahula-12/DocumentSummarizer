package org.rag.documentsummarizer.home.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rag.core.db.Document
import com.rag.core.extraction.platform.Context as PlatformContext
import documentsummarizer.feature.generated.resources.Res
import documentsummarizer.feature.generated.resources.ic_app_logo
import documentsummarizer.feature.generated.resources.ic_chevron_right
import documentsummarizer.feature.generated.resources.ic_upload
import org.jetbrains.compose.resources.painterResource
import org.rag.documentsummarizer.topBarPaddingTop
import theme.Background
import theme.Border
import theme.Lavender
import theme.PurplePrimary
import theme.TextPrimary
import theme.TextSecondary

// ── Gradient colours ────────────────────────────────────────────────────────

private val GradientStart = Color(0xFF2A1F72)
private val GradientMid   = Color(0xFF5B3DBE)
private val GradientEnd   = Color(0xFF9B6FD4)

// ── Dummy data ───────────────────────────────────────────────────────────────

private data class RecentDoc(
    val name: String,
    val size: String,
    val type: String,
    val ago: String,
    val typeColor: Color,
    val bgColor: Color,
)

//private val recentDocs = listOf(
//    RecentDoc("System Design Interview.pdf", "3.2 MB", "PDF", "2 days ago",  Color(0xFFE05252), Color(0xFFFFF0F0)),
//    RecentDoc("Architecture Notes.docx",     "1.1 MB", "DOCX", "5 days ago", Color(0xFF5252E0), Color(0xFFF0F0FF)),
//    RecentDoc("Meeting Transcript.txt",      "84 KB",  "TXT",  "1 week ago", Color(0xFF52A0E0), Color(0xFFF0F8FF)),
//    RecentDoc("Research Paper — RAG.pdf",    "5.7 MB", "PDF",  "2 weeks ago",Color(0xFFE05252), Color(0xFFFFF0F0)),
//)

// ── Composables ──────────────────────────────────────────────────────────────

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
    onSettingsClicked: () -> Unit = {},
    onOpenDocumentClick: () -> Unit = {},
    onDocClicked: (Document) -> Unit = {}
) {
    val modelPath by viewModel.modelPath.collectAsStateWithLifecycle()
    val embeddingModelPath by viewModel.embeddingModelPath.collectAsStateWithLifecycle()
    val docs by viewModel.documents.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = Background,
        topBar = {
            MainHeader(
                modelPath = modelPath,
                embeddingModelPath = embeddingModelPath,
                onSettingsClicked = onSettingsClicked,
                onOpenDocumentClick = onOpenDocumentClick,
                onFileSelected = { doc, platformContext ->
                    val mimeType = when {
                        doc.name.lowercase().endsWith(".pdf") -> "application/pdf"
                        doc.name.lowercase().endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                        doc.name.lowercase().endsWith(".txt") -> "text/plain"
                        else -> "application/pdf"
                    }
                    viewModel.ingestDocument(doc, doc.path, mimeType, platformContext)
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Spacer(Modifier.height(8.dp))
            RecentDocumentsSection(docs, onDocClicked = onDocClicked, onOpenDocumentClick = onOpenDocumentClick)
        }
    }
}

@Composable
private fun MainHeader(
    modelPath: String?,
    embeddingModelPath: String?,
    onSettingsClicked: () -> Unit = {},
    onOpenDocumentClick: () -> Unit = {},
    onFileSelected: (Document, PlatformContext?) -> Unit = { _, _ -> }
) {
    val filePicker = rememberFilePicker { document, context ->
        onFileSelected(document, context)
    }
    var showNoModelAlert by remember { mutableStateOf(false) }
    var missingModels by remember { mutableStateOf<List<String>>(emptyList()) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .drawBehind {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(GradientStart, GradientMid, GradientEnd),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    )
                )
                val waveH = size.height * 0.10f
                val path = Path().apply {
                    moveTo(0f, size.height - waveH)
                    cubicTo(
                        size.width * 0.25f, size.height,
                        size.width * 0.75f, size.height - waveH * 1.8f,
                        size.width, size.height - waveH
                    )
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(path = path, color = Background)
            }
            .padding(start = 20.dp, end = 20.dp, top = topBarPaddingTop, bottom = 36.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(Res.drawable.ic_app_logo),
                            contentDescription = "App logo",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column {
                        Text(text = "DocMind", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(text = "Chat with your documents", color = Color.White.copy(alpha = 0.80f), fontSize = 13.sp)
                    }
                }
                Text(
                    text = "Settings",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { onSettingsClicked() }
                )
            }

            OpenDocumentCard(onClick = {
                val missing = buildList {
                    if (modelPath.isNullOrBlank()) add("Chat model")
                    if (embeddingModelPath.isNullOrBlank()) add("Embedding model")
                }
                if (missing.isNotEmpty()) {
                    missingModels = missing
                    showNoModelAlert = true
                } else {
                    filePicker.launch()
                }
            })
        }
    }

    if (showNoModelAlert) {
        NoModelAlertDialog(
            missingModels = missingModels,
            onDismissRequest = { showNoModelAlert = false },
            onSettingsClick = { onSettingsClicked() },
            onCancelClick = {}
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoModelAlertDialog(
    missingModels: List<String> = listOf("Chat model", "Embedding model"),
    onDismissRequest: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onCancelClick: () -> Unit = {}
) {
    val title = if (missingModels.size > 1) "Models Not Configured" else "${missingModels.first()} Not Selected"
    val body = buildString {
        append("The following must be configured in Settings before opening a document:\n\n")
        missingModels.forEach { append("• $it\n") }
    }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = title, color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            Text(
                text = body.trim(),
                color = TextSecondary,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            TextButton(onClick = {
                onSettingsClick()
                onDismissRequest()
            }) {
                Text(text = "Go to Settings", color = PurplePrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onCancelClick()
                onDismissRequest()
            }) {
                Text(text = "Cancel", color = TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        },
        modifier = Modifier.padding(24.dp),
        properties = DialogProperties(usePlatformDefaultWidth = false)
    )
}

@Composable
private fun OpenDocumentCard(onClick: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                onClick()
            }
            .drawBehind {
                val stroke = 2.dp.toPx()
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.55f),
                    style = Stroke(
                        width = stroke,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(10.dp.toPx(), 7.dp.toPx())
                        )
                    ),
                    cornerRadius = CornerRadius(16.dp.toPx())
                )
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(Res.drawable.ic_upload),
                contentDescription = "Upload",
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Open a document",
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "PDF, DOCX, TXT — up to 50 MB",
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 12.sp
            )
        }
        Image(
            painter = painterResource(Res.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun RecentDocumentsSection(
    docs: List<Document>,
    onDocClicked: (Document) -> Unit = {},
    onOpenDocumentClick: () -> Unit = {}
) {
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "RECENT DOCUMENTS",
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Lavender),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${docs.size}",
                    color = PurplePrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (docs.isEmpty()) {
            EmptyDocumentsState(onOpenDocumentClick = onOpenDocumentClick)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                items(docs) { doc ->
                    DocumentRow(doc = doc, highlighted = doc == docs.first()) {
                        onDocClicked(doc)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDocumentsState(onOpenDocumentClick: () -> Unit = {}) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(Lavender),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(Res.drawable.ic_upload),
                contentDescription = null,
                modifier = Modifier.size(32.dp),
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(PurplePrimary)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "No documents yet",
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Open a document to start chatting",
            color = TextSecondary,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun DocumentRow(doc: Document, highlighted: Boolean, onDocClicked: (Document) -> Unit = {}) {
    val bg = if (highlighted) Lavender else Color.Transparent
    Row(
        modifier = Modifier
            .clickable{
                onDocClicked(doc)
            }
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // File type icon box
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFFFF0F0)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = doc.type.take(3),
                color = Color(0xFFE05252),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = doc.name,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = doc.sizeBytes.toString(), color = TextSecondary, fontSize = 12.sp)
                TypeChip(label = doc.type)
                Text(text = doc.createdAt.toString(), color = TextSecondary, fontSize = 12.sp)
            }
        }
        Image(
            painter = painterResource(Res.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
    }
    if (!highlighted) {
        HorizontalDivider(
            modifier = Modifier.padding(start = 76.dp),
            color = Border,
            thickness = 0.5.dp
        )
    }
}

@Composable
private fun TypeChip(label: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Lavender)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text = label, color = PurplePrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
    }
}

