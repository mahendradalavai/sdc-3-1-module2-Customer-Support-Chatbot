# Customer Support Chatbot & Analytics Suite

A modern, production-grade Android application and Python analytics ecosystem for automated customer service. Built with **Jetpack Compose**, **Material 3**, **Room Database**, and a multi-tiered **NLP Intent Detection Engine** with optional **Google Gemini API** integration.

---

## 📱 Key Features

### 1. Conversational AI & Intent Classification
- **Multi-Tiered NLP Pipeline**: Fast on-device heuristic and token-similarity intent classifier paired with intelligent fallback handling.
- **Intent Recognition**: Supports core customer intents including:
  - `ORDER_STATUS` & Tracking
  - `REFUND_REQUEST` & Return Policy
  - `BILLING_INQUIRY` & Invoices
  - `ACCOUNT_ACCESS` & Password Reset
  - `STORE_LOCATOR` & Hours
  - `HUMAN_ESCALATION` & Live Support
  - `FEEDBACK_GREETING` / General Inquiries
- **Confidence Scoring & Sentiment Analysis**: Real-time evaluation of user sentiment (Positive, Neutral, Negative, Frustrated) and intent confidence.
- **Google Gemini API Support**: Server-side or client-side Gemini fallback for complex natural language queries.

### 2. Rich Structured Response Cards
Instead of plain text replies, the chatbot renders dynamic interactive cards:
- **Order Tracking Card**: Real-time delivery progress step indicator, carrier info, and ETA.
- **Refund Assistant Card**: Step-by-step return guidance and fee estimates.
- **Billing Summary Card**: Breakdown of current charges, due dates, and payment actions.
- **Account Recovery Card**: Password reset verification flows and security advice.
- **Store Hours & Location Card**: Interactive address details and opening schedules.
- **Human Handover Card**: Seamless ticket creation and escalation to human agents.

### 3. Real-Time Analytics Dashboard
- **KPI Metrics**: Total conversations, average response latency, fallback rate percentage, and Customer Satisfaction (CSAT) scores.
- **Visual Distributions**: Intent category breakdown and sentiment distribution charts.
- **Actionable Insights**: Recommendations to improve bot responses based on high fallback queries.

### 4. Ticket Management System
- **Escalation Queue**: View customer inquiries converted into support tickets.
- **Status Lifecycle**: Track tickets across `OPEN`, `IN_PROGRESS`, and `RESOLVED` states with priority tagging (`LOW`, `MEDIUM`, `HIGH`, `URGENT`).

### 5. Interaction Logs & Data Inspector
- **Audit Trail**: Every query, detected intent, confidence score, sentiment, latency, and feedback rating is logged locally into SQLite/Room.
- **Filtering & Search**: Search logs by session ID, intent type, fallback status, or keyword.
- **Data Export**: Export interaction logs into standard JSON/CSV formats.

---

## 🐍 Python Analytics Tools (`/analytics`)

The repository includes a companion Python analytics suite for offline data science, batch reporting, and backend webhook simulation:

| Script | Description |
|---|---|
| `analytics/intent_analytics.py` | Analyzes interaction database logs for intent distribution, CSAT trends, sentiment shifts, and fallback triggers. |
| `analytics/export_interactions.py` | Exports SQLite/Room logs to JSON and CSV reports with summary statistics. |
| `analytics/intent_classifier_model.py` | Standalone TF-IDF & Naive Bayes intent classification model with training and evaluation routines. |
| `analytics/simulate_webhook.py` | Simulates customer support webhook events and payload generation for CRM/Helpdesk integration. |

### Running the Python Suite:
```bash
# Run Intent Analytics Report
python analytics/intent_analytics.py

# Export logs to JSON/CSV
python analytics/export_interactions.py

# Test the Standalone Python Intent Classifier
python analytics/intent_classifier_model.py

# Simulate CRM Webhook Events
python analytics/simulate_webhook.py
```

---

## 🛠️ Architecture & Tech Stack

### Android Application
- **Language**: Kotlin 2.0+
- **UI Framework**: Jetpack Compose with Material Design 3 (M3)
- **Architecture**: MVVM (Model-View-ViewModel) + Clean Data Layer
- **Persistence**: Room Database (SQLite) with Kotlin Coroutines & Flow
- **State Management**: Android Architecture Components (`StateFlow`, `collectAsStateWithLifecycle`)
- **Async Concurrency**: Kotlin Coroutines & Flow
- **AI Integration**: Google Gemini API via REST / SDK

### Project Structure
```text
├── analytics/                      # Python Data Science & Analytics Suite
│   ├── export_interactions.py      # Database exporter (JSON/CSV)
│   ├── intent_analytics.py         # KPI & intent distribution analytics
│   ├── intent_classifier_model.py  # Standalone NLP classifier
│   └── simulate_webhook.py         # CRM/Helpdesk webhook simulator
│
├── app/
│   ├── src/main/
│   │   ├── AndroidManifest.xml
│   │   ├── java/com/example/
│   │   │   ├── MainActivity.kt     # App entry point & bottom navigation
│   │   │   ├── data/
│   │   │   │   ├── local/          # Room DB, DAOs (Interactions, Tickets, FAQs)
│   │   │   │   ├── model/          # Entities & Data Models
│   │   │   │   └── repository/     # Data repositories & logging engine
│   │   │   ├── nlp/
│   │   │   │   ├── IntentClassifierEngine.kt  # Intent detection & heuristics
│   │   │   │   └── GeminiService.kt           # Gemini AI fallback service
│   │   │   └── ui/
│   │   │       ├── SupportViewModel.kt        # Central MVVM state management
│   │   │       ├── components/                # Reusable Compose UI widgets
│   │   │       │   ├── AnalyticsComponents.kt
│   │   │       │   ├── ChatComponents.kt
│   │   │       │   └── StructuredResponseCards.kt
│   │   │       ├── screens/                   # App screens
│   │   │       │   ├── ChatScreen.kt          # Chatbot interface
│   │   │       │   ├── AnalyticsScreen.kt     # Metrics & KPI dashboard
│   │   │       │   ├── LogsScreen.kt          # Interaction logs inspector
│   │   │       │   ├── TicketsScreen.kt       # Support ticket queue
│   │   │       │   └── PythonToolsScreen.kt   # In-app Python simulation console
│   │   │       └── theme/                     # Material 3 typography & colors
│   │   └── res/                               # App resources & drawables
│   └── build.gradle.kts
│
├── metadata.json                   # AI Studio application metadata
└── settings.gradle.kts
```

---

## 🗄️ Database Schema

The local Room database (`AppDatabase`) manages three primary entities:

1. **`interaction_logs`**
   - `id`: Primary key (auto-increment)
   - `sessionId`: Session identifier
   - `timestamp`: Epoch millisecond timestamp
   - `sender`: `USER` or `BOT`
   - `messageText`: Message payload
   - `detectedIntent`: Recognized intent category
   - `confidence`: Confidence score (0.0 to 1.0)
   - `isFallback`: Flag for fallback trigger
   - `sentiment`: Detected user sentiment
   - `latencyMs`: Response generation time in milliseconds
   - `satisfactionRating`: User CSAT feedback (1 to 5 stars)

2. **`support_tickets`**
   - `id`, `ticketNumber`, `customerEmail`, `subject`, `description`, `priority`, `status`, `createdAt`, `updatedAt`

3. **`faq_items`**
   - `id`, `category`, `question`, `answer`, `keywords`, `usageCount`

---

## 🚀 Getting Started

### Prerequisites
- **Android Studio** Ladybug (2024.2+) or later
- **JDK**: Version 17 or 21
- **Android SDK**: `compileSdk 34`, `minSdk 26`
- **Python** (Optional for analytics scripts): Python 3.9+

### Build & Run
1. Open the project in Android Studio.
2. Allow Gradle to sync dependencies.
3. Select an Android device or emulator (API 26+).
4. Click **Run** (`Shift + F10`) or run via command line:
   ```bash
   ./gradlew assembleDebug
   ```

### Configuring API Keys (Optional)
To enable advanced Gemini AI responses for unhandled queries:
1. Obtain an API key from [Google AI Studio](https://aistudio.google.com/).
2. Add your key to the `.env` file or AI Studio Secrets panel:
   ```env
   GEMINI_API_KEY=your_actual_api_key_here
   ```

---

## 📄 License
This project is licensed under the Apache 2.0 License.
