package org.rag.documentsummarizer.settings.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import documentsummarizer.feature.generated.resources.Res
import documentsummarizer.feature.generated.resources.ic_app_logo
import documentsummarizer.feature.generated.resources.ic_chevron_left
import documentsummarizer.feature.generated.resources.ic_chevron_right
import documentsummarizer.feature.generated.resources.ic_database
import documentsummarizer.feature.generated.resources.ic_layers
import documentsummarizer.feature.generated.resources.ic_model_sun
import documentsummarizer.feature.generated.resources.ic_temperature
import documentsummarizer.feature.generated.resources.ic_trash
import org.jetbrains.compose.resources.painterResource
import org.rag.documentsummarizer.topBarPaddingTop
import theme.Background
import theme.Border
import theme.Lavender
import theme.PurplePrimary
import theme.Surface
import theme.TextPrimary
import theme.TextSecondary

private val SectionLabelColor = Color(0xFFAAABC8)
private val ErrorRed          = Color(0xFFE05252)
private val ErrorRedBg        = Color(0xFFFFF0F0)
private val WarmYellowBg      = Color(0xFFFFF8EC)
private val WarmYellow        = Color(0xFFE6A840)
private val GreenBg           = Color(0xFFECFFF5)
private val GreenIcon         = Color(0xFF3DB87A)

@Preview
@Composable
fun SettingsScreen(modifier: Modifier = Modifier,onBackPressed:()->Unit={}) {
    var temperature  by remember { mutableFloatStateOf(0.3f) }
    var maxTokens    by remember { mutableStateOf("2048") }

    Scaffold(
        containerColor = Background,
        topBar         = { SettingsTopBar(onBackPressed) }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── App info card ─────────────────────────────────────────────
            AppInfoCard()

            // ── Language model section ────────────────────────────────────
            SettingsSectionLabel(text = "LANGUAGE MODEL")
            LanguageModelCard()

            // ── Inference section ─────────────────────────────────────────
            SettingsSectionLabel(text = "INFERENCE")
            InferenceCard(
                temperature  = temperature,
                onTempChange = { temperature = it },
                maxTokens    = maxTokens,
                onTokensChange = { maxTokens = it }
            )

            // ── Storage section ───────────────────────────────────────────
            SettingsSectionLabel(text = "STORAGE")
            StorageCard()

            Spacer(Modifier.height(16.dp))
        }
    }
}

// ── Top bar ───────────────────────────────────────────────────────────────────

@Composable
private fun SettingsTopBar(onBackPressed: () -> Unit={}) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Surface)
                .padding(start = 16.dp, end=16.dp, bottom = 14.dp,top= topBarPaddingTop),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Background).clickable{
                        onBackPressed()
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(Res.drawable.ic_chevron_left),
                    contentDescription = "Back",
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Text(
                text = "Settings",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        HorizontalDivider(color = Border, thickness = 0.5.dp)
    }
}

// ── Section label ─────────────────────────────────────────────────────────────

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        color = SectionLabelColor,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.sp
    )
}

// ── App info card ─────────────────────────────────────────────────────────────

@Composable
private fun AppInfoCard() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(PurplePrimary),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(Res.drawable.ic_app_logo),
                contentDescription = "DocMind logo",
                modifier = Modifier.size(30.dp)
            )
        }
        Column {
            Text(
                text = "DocMind",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Version 1.0.0 · Built with KMP",
                color = TextSecondary,
                fontSize = 13.sp
            )
        }
    }
}

// ── Language model card ───────────────────────────────────────────────────────

@Composable
private fun LanguageModelCard() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(PurplePrimary),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(Res.drawable.ic_model_sun),
                contentDescription = null,
                modifier = Modifier.size(26.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Llama 3.2 · 8B",
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "/models/llama-3.2-8b-q4.gguf",
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
        Button(
            onClick  = {},
            shape    = RoundedCornerShape(10.dp),
            colors   = ButtonDefaults.buttonColors(containerColor = Lavender),
            modifier = Modifier.height(34.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp)
        ) {
            Text(text = "Change", color = PurplePrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// ── Inference card ────────────────────────────────────────────────────────────

@Composable
private fun InferenceCard(
    temperature: Float,
    onTempChange: (Float) -> Unit,
    maxTokens: String,
    onTokensChange: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface)
    ) {
        // Temperature row
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(WarmYellowBg),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(Res.drawable.ic_temperature),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "Temperature",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Controls creativity vs. precision",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Label row with current value chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Creative ↔ Precise",
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Lavender)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text  = "%.1f".format(temperature),
                        color = PurplePrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Slider(
                value         = temperature,
                onValueChange = onTempChange,
                valueRange    = 0f..1f,
                modifier      = Modifier.fillMaxWidth(),
                colors        = SliderDefaults.colors(
                    thumbColor            = PurplePrimary,
                    activeTrackColor      = PurplePrimary,
                    inactiveTrackColor    = Lavender
                )
            )

            // Tick labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("0", "0.25", "0.5", "0.75", "1").forEach { label ->
                    Text(text = label, color = TextSecondary, fontSize = 10.sp)
                }
            }
        }

        HorizontalDivider(color = Border, thickness = 0.5.dp)

        // Max tokens row
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(GreenBg),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(Res.drawable.ic_layers),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "Max Tokens",
                        color = TextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Maximum tokens in the response",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value         = maxTokens,
                onValueChange = onTokensChange,
                modifier      = Modifier.fillMaxWidth(),
                suffix        = { Text(text = "tokens", color = TextSecondary, fontSize = 13.sp) },
                shape         = RoundedCornerShape(12.dp),
                colors        = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor    = Border,
                    focusedBorderColor      = PurplePrimary,
                    unfocusedContainerColor = Background,
                    focusedContainerColor   = Background
                ),
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontSize   = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color      = TextPrimary
                ),
                singleLine = true
            )
        }
    }
}

// ── Storage card ──────────────────────────────────────────────────────────────

@Composable
private fun StorageCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Surface)
    ) {
        // Document Cache row
        StorageRow(
            iconRes    = Res.drawable.ic_database,
            iconBg     = Lavender,
            label      = "Document Cache",
            subtitle   = "4 documents · 10.1 MB used",
            labelColor = TextPrimary,
        )

        HorizontalDivider(
            modifier  = Modifier.padding(start = 70.dp),
            color     = Border,
            thickness = 0.5.dp
        )

        // Clear All Data row
        StorageRow(
            iconRes    = Res.drawable.ic_trash,
            iconBg     = ErrorRedBg,
            label      = "Clear All Data",
            subtitle   = "Remove documents and chat history",
            labelColor = ErrorRed,
        )
    }
}

@Composable
private fun StorageRow(
    iconRes: org.jetbrains.compose.resources.DrawableResource,
    iconBg: Color,
    label: String,
    subtitle: String,
    labelColor: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = labelColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Text(text = subtitle, color = TextSecondary, fontSize = 12.sp)
        }
        Image(
            painter = painterResource(Res.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
    }
}
