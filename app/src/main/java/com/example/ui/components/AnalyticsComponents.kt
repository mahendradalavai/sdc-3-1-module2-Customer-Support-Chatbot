package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AnalyticsKpis
import com.example.data.model.Sentiment
import com.example.ui.theme.PrimaryBlue
import com.example.ui.theme.SecondaryTeal
import com.example.ui.theme.SentimentNegative
import com.example.ui.theme.SentimentNeutral
import com.example.ui.theme.SentimentPositive
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@Composable
fun MetricKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("kpi_card_$title"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(text = subtitle, fontSize = 11.sp, color = color, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun IntentDistributionChart(
    intentCounts: Map<String, Int>,
    totalCount: Int,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("intent_distribution_chart"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Detected Intents Breakdown",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Distribution across all logged queries",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (intentCounts.isEmpty()) {
                Text("No query data logged yet.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                val sorted = intentCounts.entries.sortedByDescending { it.value }.take(6)
                val maxCount = sorted.maxOfOrNull { it.value } ?: 1

                sorted.forEach { (intent, count) ->
                    val fraction = (count.toFloat() / maxCount).coerceIn(0.05f, 1f)
                    val percentage = if (totalCount > 0) (count.toFloat() / totalCount * 100).toInt() else 0

                    val isFallback = intent.contains("FALLBACK", ignoreCase = true)
                    val barColor = if (isFallback) StatusWarning else PrimaryBlue

                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = intent.replace("_", " "),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isFallback) StatusWarning else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$count ($percentage%)",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction)
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(barColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SentimentBreakdownCard(
    sentiments: Map<Sentiment, Int>,
    total: Int,
    modifier: Modifier = Modifier
) {
    val pos = sentiments[Sentiment.POSITIVE] ?: 0
    val neu = sentiments[Sentiment.NEUTRAL] ?: 0
    val neg = sentiments[Sentiment.NEGATIVE] ?: 0

    val posPct = if (total > 0) (pos.toFloat() / total * 100).toInt() else 0
    val neuPct = if (total > 0) (neu.toFloat() / total * 100).toInt() else 0
    val negPct = if (total > 0) (neg.toFloat() / total * 100).toInt() else 0

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sentiment_breakdown_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Customer Sentiment Polarity",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Multi-color segmented progress bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                if (pos > 0) {
                    Box(
                        modifier = Modifier
                            .weight(pos.toFloat().coerceAtLeast(0.1f))
                            .height(12.dp)
                            .background(SentimentPositive)
                    )
                }
                if (neu > 0) {
                    Box(
                        modifier = Modifier
                            .weight(neu.toFloat().coerceAtLeast(0.1f))
                            .height(12.dp)
                            .background(SentimentNeutral)
                    )
                }
                if (neg > 0) {
                    Box(
                        modifier = Modifier
                            .weight(neg.toFloat().coerceAtLeast(0.1f))
                            .height(12.dp)
                            .background(SentimentNegative)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                SentimentPill("Positive 😊", pos, posPct, SentimentPositive)
                SentimentPill("Neutral 😐", neu, neuPct, SentimentNeutral)
                SentimentPill("Negative 😠", neg, negPct, SentimentNegative)
            }
        }
    }
}

@Composable
private fun SentimentPill(
    label: String,
    count: Int,
    pct: Int,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = "$count ($pct%)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
    }
}
