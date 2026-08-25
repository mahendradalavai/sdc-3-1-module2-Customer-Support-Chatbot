package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InteractionDao {
    @Query("SELECT * FROM interaction_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<InteractionLogEntity>>

    @Query("SELECT * FROM interaction_logs WHERE sender = 'USER' ORDER BY timestamp DESC")
    fun getUserQueries(): Flow<List<InteractionLogEntity>>

    @Query("SELECT * FROM interaction_logs WHERE isFallback = 1 ORDER BY timestamp DESC")
    fun getFallbackLogs(): Flow<List<InteractionLogEntity>>

    @Query("SELECT * FROM interaction_logs WHERE detectedIntent = :intent ORDER BY timestamp DESC")
    fun getLogsByIntent(intent: String): Flow<List<InteractionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: InteractionLogEntity): Long

    @Query("UPDATE interaction_logs SET satisfactionRating = :rating, userFeedbackText = :feedback WHERE id = :id")
    suspend fun updateRating(id: Long, rating: Int, feedback: String?)

    @Query("SELECT COUNT(*) FROM interaction_logs WHERE sender = 'USER'")
    fun getTotalQueriesCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM interaction_logs WHERE isFallback = 1")
    fun getFallbackCount(): Flow<Int>

    @Query("DELETE FROM interaction_logs")
    suspend fun clearAllLogs()
}

@Dao
interface SupportTicketDao {
    @Query("SELECT * FROM support_tickets ORDER BY createdAt DESC")
    fun getAllTickets(): Flow<List<SupportTicketEntity>>

    @Query("SELECT * FROM support_tickets WHERE status = 'OPEN' ORDER BY createdAt DESC")
    fun getOpenTickets(): Flow<List<SupportTicketEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTicket(ticket: SupportTicketEntity)

    @Update
    suspend fun updateTicket(ticket: SupportTicketEntity)

    @Query("UPDATE support_tickets SET status = :status, resolutionNotes = :notes WHERE ticketId = :ticketId")
    suspend fun resolveTicket(ticketId: String, status: String, notes: String?)
}

@Dao
interface FAQDao {
    @Query("SELECT * FROM faq_items")
    fun getAllFAQs(): Flow<List<FAQEntity>>

    @Query("SELECT * FROM faq_items WHERE matchedIntent = :intent LIMIT 1")
    suspend fun getFAQForIntent(intent: String): FAQEntity?

    @Query("SELECT * FROM faq_items WHERE question LIKE '%' || :query || '%' OR keywords LIKE '%' || :query || '%'")
    suspend fun searchFAQs(query: String): List<FAQEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(faqs: List<FAQEntity>)

    @Query("SELECT COUNT(*) FROM faq_items")
    suspend fun count(): Int
}
