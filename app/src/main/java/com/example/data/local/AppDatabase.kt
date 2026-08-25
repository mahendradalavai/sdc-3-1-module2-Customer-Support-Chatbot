package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        InteractionLogEntity::class,
        SupportTicketEntity::class,
        FAQEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun interactionDao(): InteractionDao
    abstract fun ticketDao(): SupportTicketDao
    abstract fun faqDao(): FAQDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "customer_support_database"
                )
                .addCallback(DatabaseCallback(scope))
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class DatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateInitialData(database.faqDao(), database.ticketDao(), database.interactionDao())
                    }
                }
            }
        }

        private suspend fun populateInitialData(
            faqDao: FAQDao,
            ticketDao: SupportTicketDao,
            interactionDao: InteractionDao
        ) {
            // Prepopulate FAQ Knowledge Base
            val initialFaqs = listOf(
                FAQEntity(
                    category = "Shipping & Logistics",
                    question = "How can I track my shipment or check delivery status?",
                    answer = "You can track your package anytime by entering your Order ID (e.g. #ORD-9842) in the chat or on our tracking portal. Standard shipping takes 3-5 business days.",
                    matchedIntent = "ORDER_STATUS",
                    keywords = "track order shipping tracking delivery where is package"
                ),
                FAQEntity(
                    category = "Returns & Refunds",
                    question = "What is your refund and return policy?",
                    answer = "We offer a 30-day hassle-free return policy on all eligible items. Pre-paid return shipping labels are generated automatically once requested.",
                    matchedIntent = "REFUND_RETURN",
                    keywords = "refund return return window money back exchange damaged broken"
                ),
                FAQEntity(
                    category = "Billing & Payments",
                    question = "How do I download my monthly invoice or receipt?",
                    answer = "Invoices and receipts can be downloaded as PDF from your Account > Billing section, or simply ask our support bot to generate your latest invoice.",
                    matchedIntent = "BILLING_INVOICE",
                    keywords = "invoice receipt billing overcharged tax statement payment"
                ),
                FAQEntity(
                    category = "Account Security",
                    question = "How do I reset my password or enable Two-Factor Authentication?",
                    answer = "Go to Security Settings to reset password or enable 2FA using Google Authenticator or SMS verification.",
                    matchedIntent = "ACCOUNT_SECURITY",
                    keywords = "password reset 2fa two-factor account locked security email"
                ),
                FAQEntity(
                    category = "Technical Support",
                    question = "My app or device is crashing, what should I do?",
                    answer = "First, try force closing and reopening the app. Ensure you are running the latest version, then clear cache or perform a power cycle.",
                    matchedIntent = "TECH_SUPPORT",
                    keywords = "crash bug error not working freeze bluetooth glitch firmware"
                ),
                FAQEntity(
                    category = "Store & Contact",
                    question = "What are the live support operating hours?",
                    answer = "Our live customer support representatives are available Monday to Friday from 8:00 AM to 8:00 PM EST, and Saturday from 9:00 AM to 5:00 PM EST.",
                    matchedIntent = "STORE_CONTACT",
                    keywords = "hours contact phone live agent support number location"
                )
            )
            faqDao.insertAll(initialFaqs)

            // Seed a few initial historical analytics logs for immediate rich dashboard visualization
            val sampleLogs = listOf(
                InteractionLogEntity(
                    sessionId = "sess_demo_1",
                    timestamp = System.currentTimeMillis() - 86400000L * 2,
                    sender = "USER",
                    messageText = "Where is my order #ORD-9842?",
                    detectedIntent = "ORDER_STATUS",
                    confidence = 0.96f,
                    isFallback = false,
                    sentiment = "NEUTRAL",
                    latencyMs = 38,
                    satisfactionRating = 5,
                    userFeedbackText = "Super fast tracking update!"
                ),
                InteractionLogEntity(
                    sessionId = "sess_demo_2",
                    timestamp = System.currentTimeMillis() - 86400000L,
                    sender = "USER",
                    messageText = "I need to return a damaged wireless keyboard",
                    detectedIntent = "REFUND_RETURN",
                    confidence = 0.94f,
                    isFallback = false,
                    sentiment = "NEGATIVE",
                    latencyMs = 52,
                    satisfactionRating = 4,
                    userFeedbackText = "Generated the label quickly."
                ),
                InteractionLogEntity(
                    sessionId = "sess_demo_3",
                    timestamp = System.currentTimeMillis() - 43200000L,
                    sender = "USER",
                    messageText = "Can I get my VAT invoice for March?",
                    detectedIntent = "BILLING_INVOICE",
                    confidence = 0.92f,
                    isFallback = false,
                    sentiment = "NEUTRAL",
                    latencyMs = 41,
                    satisfactionRating = 5
                ),
                InteractionLogEntity(
                    sessionId = "sess_demo_4",
                    timestamp = System.currentTimeMillis() - 21600000L,
                    sender = "USER",
                    messageText = "flim flam zim zam non-sense query",
                    detectedIntent = "FALLBACK",
                    confidence = 0.25f,
                    isFallback = true,
                    sentiment = "NEUTRAL",
                    latencyMs = 82,
                    satisfactionRating = 3
                ),
                InteractionLogEntity(
                    sessionId = "sess_demo_5",
                    timestamp = System.currentTimeMillis() - 10800000L,
                    sender = "USER",
                    messageText = "Connect me to an actual human support manager",
                    detectedIntent = "HUMAN_ESCALATION",
                    confidence = 0.97f,
                    isFallback = false,
                    sentiment = "NEGATIVE",
                    latencyMs = 46,
                    satisfactionRating = 4
                )
            )
            for (log in sampleLogs) {
                interactionDao.insertLog(log)
            }

            // Seed initial sample ticket
            ticketDao.insertTicket(
                SupportTicketEntity(
                    ticketId = "TICK-7492",
                    customerName = "Alex Rivera",
                    userEmail = "alex.rivera@example.com",
                    category = "Hardware Replacement",
                    subject = "Audio crackle on left channel after firmware update",
                    description = "Customer verified power cycle and re-pairing; headphone driver diagnostic failed. Requested warranty replacement unit.",
                    priority = "HIGH",
                    status = "OPEN",
                    createdAt = System.currentTimeMillis() - 3600000L * 3,
                    agentAssigned = "Sarah Chen (Tier 2)"
                )
            )
        }
    }
}
