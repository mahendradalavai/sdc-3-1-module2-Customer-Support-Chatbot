package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.InteractionLogEntity
import com.example.ui.SupportViewModel
import com.example.ui.theme.CodeBackground
import com.example.ui.theme.CodeText
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.SentimentNegative
import com.example.ui.theme.SentimentNeutral
import com.example.ui.theme.SentimentPositive
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LogsScreen(
    viewModel: SupportViewModel,
    modifier: Modifier = Modifier
) {
    val logs by viewModel.allLogs.collectAsStateWithLifecycle()
    val filterIntent by viewModel.logsFilterIntent.collectAsStateWithLifecycle()
    val onlyFallback by viewModel.logsOnlyFallback.collectAsStateWithLifecycle()
    val searchQuery by viewModel.logsSearchQuery.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var selectedLogForDetail by remember { mutableStateOf<InteractionLogEntity?>(null) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportContent by remember { mutableStateOf("") }
    var exportType by remember { mutableStateOf("JSON") }

    // Filter logs
    val filteredLogs = logs.filter { log ->
        val matchesIntent = filterIntent == null || log.detectedIntent.equals(filterIntent, ignoreCase = true)
        val matchesFallback = !onlyFallback || log.isFallback
        val matchesSearch = searchQuery.isBlank() ||
                log.messageText.contains(searchQuery, ignoreCase = true) ||
                log.detectedIntent.contains(searchQuery, ignoreCase = true) ||
                log.sessionId.contains(searchQuery, ignoreCase = true)
        matchesIntent && matchesFallback && matchesSearch
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .testTag("logs_screen")
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Interaction Database Logs",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${filteredLogs.size} of ${logs.size} interactions in Room DB",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = {
                        exportType = "JSON"
                        exportContent = viewModel.exportDatabaseAsJson()
                        showExportDialog = true
                    },
                    modifier = Modifier.testTag("export_json_button")
                ) {
                    Icon(imageVector = Icons.Default.Download, contentDescription = "Export Logs", tint = PrimaryBlue)
                }

                IconButton(
                    onClick = { viewModel.clearAllLogs() },
                    modifier = Modifier.testTag("clear_logs_button")
                ) {
                    Icon(imageVector = Icons.Default.DeleteSweep, contentDescription = "Clear Logs", tint = StatusError)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { viewModel.setLogsSearchQuery(it) },
            placeholder = { Text("Search logs by keyword, intent, or session...", fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.setLogsSearchQuery("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("logs_search_input"),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryBlue,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
            ),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Filter chips row
        val intents = listOf("ALL", "FALLBACK ONLY", "ORDER_STATUS", "REFUND_RETURN", "BILLING_INVOICE", "TECH_SUPPORT", "HUMAN_ESCALATION")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(intents) { item ->
                val isSelected = when (item) {
                    "ALL" -> filterIntent == null && !onlyFallback
                    "FALLBACK ONLY" -> onlyFallback
                    else -> filterIntent == item && !onlyFallback
                }

                FilterChip(
                    selected = isSelected,
                    onClick = {
                        when (item) {
                            "ALL" -> {
                                viewModel.setLogsFilterIntent(null)
                                if (onlyFallback) viewModel.toggleLogsOnlyFallback()
                            }
                            "FALLBACK ONLY" -> {
                                viewModel.setLogsFilterIntent(null)
                                viewModel.toggleLogsOnlyFallback()
                            }
                            else -> {
                                if (onlyFallback) viewModel.toggleLogsOnlyFallback()
                                viewModel.setLogsFilterIntent(if (filterIntent == item) null else item)
                            }
                        }
                    },
                    label = { Text(item.replace("_", " "), fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (item == "FALLBACK ONLY") StatusWarning else PrimaryBlue,
                        selectedLabelColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Logs list
        if (filteredLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text("No interaction logs match your filter.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredLogs, key = { it.id }) { log ->
                    LogItemCard(
                        log = log,
                        onClick = { selectedLogForDetail = log }
                    )
                }
            }
        }
    }

    // Detail Modal Dialog
    selectedLogForDetail?.let { log ->
        val timeFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        AlertDialog(
            onDismissRequest = { selectedLogForDetail = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Interaction Trace #${log.id}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text("Message Query:", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(log.messageText, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))

                    Text("Detected Intent: ${log.detectedIntent}", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text("Confidence Score: ${(log.confidence * 100).toInt()}%", fontSize = 12.sp)
                    Text("Fallback Triggered: ${log.isFallback}", fontSize = 12.sp, color = if (log.isFallback) StatusWarning else StatusSuccess)
                    Text("Sentiment: ${log.sentiment}", fontSize = 12.sp)
                    Text("Latency: ${log.latencyMs} ms", fontSize = 12.sp)
                    Text("Session ID: ${log.sessionId}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Timestamp: ${timeFormatter.format(Date(log.timestamp))}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    if (log.satisfactionRating != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Customer CSAT: ⭐ ${log.satisfactionRating} / 5", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryBlue)
                    }

                    if (log.extractedEntitiesJson != "{}" && log.extractedEntitiesJson.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Extracted Entities JSON:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp)),
                            color = CodeBackground
                        ) {
                            Text(
                                text = log.extractedEntitiesJson,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = CodeText,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { selectedLogForDetail = null }) {
                    Text("Close")
                }
            }
        )
    }

    // Export Dialog
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Export Interaction Data ($exportType)", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                exportType = "JSON"
                                exportContent = viewModel.exportDatabaseAsJson()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (exportType == "JSON") PrimaryBlue else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (exportType == "JSON") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text("JSON Format", fontSize = 11.sp)
                        }
                        Button(
                            onClick = {
                                exportType = "CSV"
                                exportContent = viewModel.exportDatabaseAsCsv()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (exportType == "CSV") PrimaryBlue else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (exportType == "CSV") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text("CSV Format", fontSize = 11.sp)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = CodeBackground
                    ) {
                        LazyColumn(modifier = Modifier.padding(8.dp)) {
                            item {
                                Text(
                                    text = exportContent,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = CodeText
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    clipboardManager.setText(AnnotatedString(exportContent))
                    Toast.makeText(context, "Copied $exportType export to clipboard!", Toast.LENGTH_SHORT).show()
                    showExportDialog = false
                }) {
                    Text("Copy to Clipboard")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun LogItemCard(
    log: InteractionLogEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }
    val formattedTime = remember(log.timestamp) { timeFormatter.format(Date(log.timestamp)) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("log_card_${log.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = if (log.isFallback) StatusWarning.copy(alpha = 0.15f) else PrimaryBlue.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = log.detectedIntent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (log.isFallback) StatusWarning else PrimaryBlue,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${(log.confidence * 100).toInt()}% conf",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = formattedTime,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = log.messageText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when (log.sentiment.uppercase()) {
                            "POSITIVE" -> "Sentiment: Positive 😊"
                            "NEGATIVE" -> "Sentiment: Negative 😠"
                            else -> "Sentiment: Neutral 😐"
                        },
                        fontSize = 10.sp,
                        color = when (log.sentiment.uppercase()) {
                            "POSITIVE" -> SentimentPositive
                            "NEGATIVE" -> SentimentNegative
                            else -> SentimentNeutral
                        }
                    )
                    Text(text = "• ${log.latencyMs}ms", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                if (log.satisfactionRating != null) {
                    Text(
                        text = "⭐ ${log.satisfactionRating}/5",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryBlue
                    )
                }
            }
        }
    }
}
