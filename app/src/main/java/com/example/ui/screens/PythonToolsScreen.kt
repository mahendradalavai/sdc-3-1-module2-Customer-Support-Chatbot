package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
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
import com.example.ui.SupportViewModel
import com.example.ui.theme.CodeBackground
import com.example.ui.theme.CodeComment
import com.example.ui.theme.CodeFunction
import com.example.ui.theme.CodeKeyword
import com.example.ui.theme.CodeString
import com.example.ui.theme.CodeText
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.SecondaryTeal
import com.example.ui.theme.StatusSuccess

@Composable
fun PythonToolsScreen(
    viewModel: SupportViewModel,
    modifier: Modifier = Modifier
) {
    val pythonOutput by viewModel.pythonConsoleOutput.collectAsStateWithLifecycle()
    val isRunning by viewModel.isPythonRunning.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var selectedScriptIndex by remember { mutableStateOf(0) }
    val scripts = listOf(
        Pair("intent_analytics.py", getScriptCodeAnalytics()),
        Pair("intent_classifier_model.py", getScriptCodeClassifier()),
        Pair("export_interactions.py", getScriptCodeExporter()),
        Pair("simulate_webhook.py", getScriptCodeWebhook())
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
            .testTag("python_tools_screen")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Python Analytics & NLP Suite",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Standalone scripts & real-time execution engine",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Script Selector Tabs
        ScrollableScriptSelector(
            scripts = scripts.map { it.first },
            selectedIndex = selectedScriptIndex,
            onSelect = { selectedScriptIndex = it }
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Action Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { viewModel.runPythonScriptSimulation(scripts[selectedScriptIndex].first) },
                enabled = !isRunning,
                colors = ButtonDefaults.buttonColors(containerColor = StatusSuccess),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("run_python_button")
            ) {
                if (isRunning) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Executing...", fontSize = 12.sp)
                } else {
                    Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Run ${scripts[selectedScriptIndex].first}", fontSize = 12.sp)
                }
            }

            OutlinedButton(
                onClick = {
                    clipboardManager.setText(AnnotatedString(scripts[selectedScriptIndex].second))
                    Toast.makeText(context, "Copied Python source code!", Toast.LENGTH_SHORT).show()
                },
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Copy Code", fontSize = 11.sp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Python Code Viewer Box (Upper half)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1.1f),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = CodeBackground)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Code, contentDescription = null, tint = CodeFunction, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "analytics/${scripts[selectedScriptIndex].first}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = CodeText
                        )
                    }
                    Text(text = "Python 3.11", fontSize = 10.sp, color = CodeComment)
                }

                Spacer(modifier = Modifier.height(8.dp))

                val codeScrollState = rememberScrollState()
                Box(modifier = Modifier.weight(1f).verticalScroll(codeScrollState)) {
                    Text(
                        text = scripts[selectedScriptIndex].second,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = CodeText,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive Console Output (Lower half)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.9f),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Terminal, contentDescription = null, tint = StatusSuccess, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Live Terminal Console Output",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = StatusSuccess
                        )
                    }
                    if (pythonOutput.isNotBlank()) {
                        Text(
                            text = "EXIT: 0",
                            fontSize = 10.sp,
                            color = StatusSuccess,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                val outputScroll = rememberScrollState()
                Box(modifier = Modifier.weight(1f).verticalScroll(outputScroll)) {
                    Text(
                        text = if (pythonOutput.isBlank()) "$ Ready. Tap 'Run Script' above to compute live analytics from database." else pythonOutput,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = if (pythonOutput.isBlank()) Color(0xFF64748B) else Color(0xFFE2E8F0),
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ScrollableScriptSelector(
    scripts: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        scripts.forEachIndexed { index, name ->
            FilterChip(
                selected = selectedIndex == index,
                onClick = { onSelect(index) },
                label = { Text(name, fontSize = 11.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = PrimaryBlue,
                    selectedLabelColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp)
            )
        }
    }
}

fun getScriptCodeAnalytics(): String = """
import json
import sqlite3
from collections import Counter

class InteractionAnalytics:
    def __init__(self, db_path="customer_support.db"):
        self.db = db_path

    def compute_kpis(self, logs):
        total = len(logs)
        fallbacks = sum(1 for log in logs if log.get("isFallback"))
        fallback_rate = (fallbacks / total * 100) if total else 0
        avg_conf = sum(log["confidence"] for log in logs) / total if total else 0
        
        intents = Counter(l["detectedIntent"] for l in logs)
        return {
            "total_queries": total,
            "fallback_rate": round(fallback_rate, 2),
            "avg_confidence": round(avg_conf, 3),
            "top_intents": dict(intents.most_common(5))
        }

if __name__ == "__main__":
    print("Running InteractionAnalytics Engine...")
""".trimIndent()

fun getScriptCodeClassifier(): String = """
import re

INTENT_RULES = {
    "ORDER_STATUS": ["order", "package", "track", "shipment", "delivery"],
    "REFUND_RETURN": ["refund", "return", "damaged", "broken", "exchange"],
    "BILLING_INVOICE": ["billing", "invoice", "receipt", "charge", "card"],
    "TECH_SUPPORT": ["crash", "bug", "error", "not working", "bluetooth"],
    "HUMAN_ESCALATION": ["human", "agent", "person", "representative"]
}

class SupportIntentClassifier:
    def classify(self, text: str):
        clean = text.lower()
        for intent, kws in INTENT_RULES.items():
            if any(kw in clean for kw in kws):
                return intent, 0.95, False
        return "FALLBACK", 0.20, True
""".trimIndent()

fun getScriptCodeExporter(): String = """
import csv, json

def export_logs_to_csv(logs, filename="interactions.csv"):
    with open(filename, 'w', newline='') as f:
        writer = csv.DictWriter(f, fieldnames=logs[0].keys())
        writer.writeheader()
        writer.writerows(logs)
    print(f"Exported {len(logs)} rows to {filename}")
""".trimIndent()

fun getScriptCodeWebhook(): String = """
import json

def dispatch_escalation_to_crm(ticket_payload):
    print(f"[CRM] Pushing ticket #{ticket_payload['ticketId']} to Zendesk...")
    return {"status": "QUEUED", "response_code": 200}
""".trimIndent()
