package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.SupportViewModel
import com.example.ui.components.IntentDistributionChart
import com.example.ui.components.MetricKpiCard
import com.example.ui.components.SentimentBreakdownCard
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.SecondaryTeal
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@Composable
fun AnalyticsScreen(
    viewModel: SupportViewModel,
    modifier: Modifier = Modifier
) {
    val kpis by viewModel.analyticsKpis.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(16.dp)
            .testTag("analytics_screen")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Customer Support Analytics",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Real-time intent, sentiment & fallback metrics",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 4 Primary KPI Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricKpiCard(
                title = "Total Inquiries",
                value = "${kpis.totalInteractions}",
                subtitle = "Logged in SQLite",
                icon = Icons.Default.QuestionAnswer,
                color = PrimaryBlue,
                modifier = Modifier.weight(1f)
            )
            MetricKpiCard(
                title = "Fallback Rate",
                value = "${"%.1f".format(kpis.fallbackRatePct)}%",
                subtitle = "${kpis.fallbackCount} unhandled queries",
                icon = Icons.Default.ReportProblem,
                color = if (kpis.fallbackRatePct > 20f) StatusWarning else StatusSuccess,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricKpiCard(
                title = "CSAT Rating",
                value = "${"%.1f".format(kpis.csatScorePct)}%",
                subtitle = "${kpis.positiveRatingsCount} positive ratings",
                icon = Icons.Default.ThumbUp,
                color = StatusSuccess,
                modifier = Modifier.weight(1f)
            )
            MetricKpiCard(
                title = "Avg Latency",
                value = "${kpis.averageLatencyMs} ms",
                subtitle = "Sub-100ms NLP",
                icon = Icons.Default.Speed,
                color = SecondaryTeal,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Intent Distribution Bar Chart
        IntentDistributionChart(
            intentCounts = kpis.intentDistribution,
            totalCount = kpis.totalInteractions
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Customer Sentiment Breakdown
        SentimentBreakdownCard(
            sentiments = kpis.sentimentDistribution,
            total = kpis.totalInteractions
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Escalation Tickets Summary Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = CardDefaults.outlinedCardBorder()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Human Escalation Queue",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${kpis.openTicketsCount} tickets waiting for agent assignment",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = { viewModel.setTab(3) }, // switch to tickets tab
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                ) {
                    Text("View Tickets", fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
