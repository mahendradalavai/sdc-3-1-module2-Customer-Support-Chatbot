package com.example.data.repository

import com.example.data.local.FAQDao
import com.example.data.local.FAQEntity
import com.example.data.local.InteractionDao
import com.example.data.local.InteractionLogEntity
import com.example.data.local.SupportTicketDao
import com.example.data.local.SupportTicketEntity
import com.example.data.model.AnalyticsKpis
import com.example.data.model.Sentiment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class SupportRepository(
    private val interactionDao: InteractionDao,
    private val ticketDao: SupportTicketDao,
    private val faqDao: FAQDao
) {
    val allLogs: Flow<List<InteractionLogEntity>> = interactionDao.getAllLogs()
    val fallbackLogs: Flow<List<InteractionLogEntity>> = interactionDao.getFallbackLogs()
    val allTickets: Flow<List<SupportTicketEntity>> = ticketDao.getAllTickets()
    val openTickets: Flow<List<SupportTicketEntity>> = ticketDao.getOpenTickets()
    val allFaqs: Flow<List<FAQEntity>> = faqDao.getAllFAQs()

    val analyticsKpis: Flow<AnalyticsKpis> = combine(
        interactionDao.getAllLogs(),
        ticketDao.getAllTickets()
    ) { logs, tickets ->
        val userLogs = logs.filter { it.sender == "USER" }
        val total = userLogs.size
        val fallbacks = userLogs.count { it.isFallback }
        val fallbackRate = if (total > 0) (fallbacks.toFloat() / total) * 100f else 0f
        val avgConfidence = if (total > 0) userLogs.map { it.confidence }.average().toFloat() else 0f
        val avgLatency = if (total > 0) userLogs.map { it.latencyMs }.average().toLong() else 0L

        val ratings = userLogs.mapNotNull { it.satisfactionRating }
        val positiveRatings = ratings.count { it >= 4 }
        val csatPct = if (ratings.isNotEmpty()) (positiveRatings.toFloat() / ratings.size) * 100f else 0f

        val intentMap = userLogs.groupingBy { it.detectedIntent }.eachCount()
        val sentimentMap = mutableMapOf(
            Sentiment.POSITIVE to 0,
            Sentiment.NEUTRAL to 0,
            Sentiment.NEGATIVE to 0
        )
        for (log in userLogs) {
            when (log.sentiment.uppercase()) {
                "POSITIVE" -> sentimentMap[Sentiment.POSITIVE] = (sentimentMap[Sentiment.POSITIVE] ?: 0) + 1
                "NEGATIVE" -> sentimentMap[Sentiment.NEGATIVE] = (sentimentMap[Sentiment.NEGATIVE] ?: 0) + 1
                else -> sentimentMap[Sentiment.NEUTRAL] = (sentimentMap[Sentiment.NEUTRAL] ?: 0) + 1
            }
        }

        AnalyticsKpis(
            totalInteractions = total,
            fallbackCount = fallbacks,
            fallbackRatePct = fallbackRate,
            averageConfidence = avgConfidence,
            averageLatencyMs = avgLatency,
            csatScorePct = csatPct,
            positiveRatingsCount = positiveRatings,
            totalRatingsCount = ratings.size,
            intentDistribution = intentMap,
            sentimentDistribution = sentimentMap,
            openTicketsCount = tickets.count { it.status == "OPEN" }
        )
    }

    suspend fun logInteraction(log: InteractionLogEntity): Long {
        return interactionDao.insertLog(log)
    }

    suspend fun updateFeedback(logId: Long, rating: Int, feedbackText: String?) {
        interactionDao.updateRating(logId, rating, feedbackText)
    }

    suspend fun createSupportTicket(ticket: SupportTicketEntity) {
        ticketDao.insertTicket(ticket)
    }

    suspend fun resolveTicket(ticketId: String, status: String, notes: String?) {
        ticketDao.resolveTicket(ticketId, status, notes)
    }

    suspend fun clearLogs() {
        interactionDao.clearAllLogs()
    }
}
