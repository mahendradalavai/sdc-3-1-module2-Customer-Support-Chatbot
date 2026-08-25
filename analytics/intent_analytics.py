"""
Customer Support Intent Analytics Engine
Analyzes SQLite / Room database interaction logs for:
- Intent classification distribution
- Fallback rate & triggers
- Customer Satisfaction (CSAT) score
- Sentiment trends
- Latency and resolution metrics
"""

import json
import sqlite3
import datetime
from collections import Counter
from typing import Dict, List, Any, Optional

class InteractionAnalytics:
    def __init__(self, db_path: Optional[str] = None):
        self.db_path = db_path
        self.sample_logs = self._load_mock_or_db()

    def _load_mock_or_db(self) -> List[Dict[str, Any]]:
        if self.db_path:
            try:
                conn = sqlite3.connect(self.db_path)
                cursor = conn.cursor()
                cursor.execute("SELECT id, sessionId, timestamp, sender, messageText, detectedIntent, confidence, isFallback, sentiment, latencyMs, satisfactionRating FROM interaction_logs")
                rows = cursor.fetchall()
                conn.close()
                return [
                    {
                        "id": r[0], "sessionId": r[1], "timestamp": r[2],
                        "sender": r[3], "messageText": r[4], "detectedIntent": r[5],
                        "confidence": r[6], "isFallback": bool(r[7]), "sentiment": r[8],
                        "latencyMs": r[9], "satisfactionRating": r[10]
                    } for r in rows
                ]
            except Exception as e:
                print(f"[WARN] Failed to connect to DB '{self.db_path}': {e}. Using simulated log data.")

        # Default sample logs for standalone analytics runs
        return [
            {"id": 1, "sessionId": "sess_101", "sender": "USER", "messageText": "Where is my order #ORD-9842?", "detectedIntent": "ORDER_STATUS", "confidence": 0.96, "isFallback": False, "sentiment": "NEUTRAL", "latencyMs": 42, "satisfactionRating": 5},
            {"id": 2, "sessionId": "sess_102", "sender": "USER", "messageText": "I want to return a broken headset", "detectedIntent": "REFUND_RETURN", "confidence": 0.92, "isFallback": False, "sentiment": "NEGATIVE", "latencyMs": 58, "satisfactionRating": 4},
            {"id": 3, "sessionId": "sess_103", "sender": "USER", "messageText": "Can I get an invoice for last month?", "detectedIntent": "BILLING_INVOICE", "confidence": 0.94, "isFallback": False, "sentiment": "NEUTRAL", "latencyMs": 39, "satisfactionRating": 5},
            {"id": 4, "sessionId": "sess_104", "sender": "USER", "messageText": "blorp zorp quantum flux", "detectedIntent": "FALLBACK", "confidence": 0.22, "isFallback": True, "sentiment": "NEUTRAL", "latencyMs": 85, "satisfactionRating": 2},
            {"id": 5, "sessionId": "sess_105", "sender": "USER", "messageText": "How do I reset my account password?", "detectedIntent": "ACCOUNT_SECURITY", "confidence": 0.98, "isFallback": False, "sentiment": "NEUTRAL", "latencyMs": 35, "satisfactionRating": 5},
            {"id": 6, "sessionId": "sess_106", "sender": "USER", "messageText": "I need to talk to a real person right now!", "detectedIntent": "HUMAN_ESCALATION", "confidence": 0.97, "isFallback": False, "sentiment": "NEGATIVE", "latencyMs": 48, "satisfactionRating": 3},
            {"id": 7, "sessionId": "sess_107", "sender": "USER", "messageText": "Cancel my Pro subscription", "detectedIntent": "SUBSCRIPTION_MANAGE", "confidence": 0.91, "isFallback": False, "sentiment": "NEGATIVE", "latencyMs": 50, "satisfactionRating": 4},
            {"id": 8, "sessionId": "sess_108", "sender": "USER", "messageText": "App keeps crashing on startup", "detectedIntent": "TECH_SUPPORT", "confidence": 0.89, "isFallback": False, "sentiment": "NEGATIVE", "latencyMs": 62, "satisfactionRating": 5},
            {"id": 9, "sessionId": "sess_109", "sender": "USER", "messageText": "What are your customer service hours?", "detectedIntent": "STORE_CONTACT", "confidence": 0.95, "isFallback": False, "sentiment": "POSITIVE", "latencyMs": 31, "satisfactionRating": 5},
            {"id": 10, "sessionId": "sess_110", "sender": "USER", "messageText": "how do I do the thing with the stuff", "detectedIntent": "FALLBACK", "confidence": 0.31, "isFallback": True, "sentiment": "NEUTRAL", "latencyMs": 92, "satisfactionRating": 3},
        ]

    def compute_kpis(self) -> Dict[str, Any]:
        total_queries = len(self.sample_logs)
        if total_queries == 0:
            return {"total_queries": 0, "fallback_rate_pct": 0, "avg_confidence": 0, "csat_pct": 0, "avg_latency_ms": 0}

        fallbacks = sum(1 for log in self.sample_logs if log.get("isFallback"))
        fallback_rate = (fallbacks / total_queries) * 100.0
        avg_confidence = sum(log.get("confidence", 0.0) for log in self.sample_logs) / total_queries
        avg_latency = sum(log.get("latencyMs", 0) for log in self.sample_logs) / total_queries

        ratings = [log["satisfactionRating"] for log in self.sample_logs if log.get("satisfactionRating") is not None]
        positive_ratings = sum(1 for r in ratings if r >= 4)
        csat_score = (positive_ratings / len(ratings) * 100.0) if ratings else 0.0

        intents = Counter(log.get("detectedIntent", "UNKNOWN") for log in self.sample_logs)
        sentiments = Counter(log.get("sentiment", "NEUTRAL") for log in self.sample_logs)

        return {
            "total_queries": total_queries,
            "fallback_count": fallbacks,
            "fallback_rate_pct": round(fallback_rate, 2),
            "avg_confidence": round(avg_confidence, 3),
            "avg_latency_ms": round(avg_latency, 1),
            "csat_pct": round(csat_score, 1),
            "top_intents": dict(intents.most_common()),
            "sentiment_distribution": dict(sentiments)
        }

    def print_terminal_report(self):
        kpis = self.compute_kpis()
        print("\n" + "="*50)
        print("    CUSTOMER SUPPORT CHATBOT ANALYTICS REPORT    ")
        print("="*50)
        print(f"Total Customer Interactions: {kpis['total_queries']}")
        print(f"Fallback Rate:              {kpis['fallback_rate_pct']}% ({kpis['fallback_count']} fallback events)")
        print(f"Mean Intent Confidence:     {kpis['avg_confidence'] * 100:.1f}%")
        print(f"Customer Satisfaction (CSAT): {kpis['csat_pct']}%")
        print(f"Average Response Latency:   {kpis['avg_latency_ms']} ms")
        print("\n--- INTENT DISTRIBUTION ---")
        for intent, count in kpis['top_intents'].items():
            bar = "█" * count
            print(f"  {intent.ljust(22)}: {bar} ({count})")
        print("\n--- SENTIMENT BREAKDOWN ---")
        for sentiment, count in kpis['sentiment_distribution'].items():
            print(f"  {sentiment.ljust(12)}: {count}")
        print("="*50 + "\n")

if __name__ == "__main__":
    engine = InteractionAnalytics()
    engine.print_terminal_report()
