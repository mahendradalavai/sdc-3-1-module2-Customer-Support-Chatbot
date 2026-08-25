"""
Customer Support Database Log Exporter
Dumps interaction analytics logs to JSON and CSV formats for external BI tooling.
"""

import csv
import json
import os
import sys
from typing import List, Dict, Any

def export_logs_to_csv(logs: List[Dict[str, Any]], filepath: str = "interaction_logs.csv") -> str:
    if not logs:
        return ""
    keys = ["id", "sessionId", "timestamp", "sender", "messageText", "detectedIntent", "confidence", "isFallback", "sentiment", "latencyMs", "satisfactionRating"]
    with open(filepath, mode="w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=keys)
        writer.writeheader()
        for log in logs:
            writer.writerow({k: log.get(k, "") for k in keys})
    return os.path.abspath(filepath)

def export_logs_to_json(logs: List[Dict[str, Any]], filepath: str = "interaction_logs.json") -> str:
    with open(filepath, mode="w", encoding="utf-8") as f:
        json.dump({"exported_at": "2026-08-24T21:50:00Z", "total_records": len(logs), "interactions": logs}, f, indent=2)
    return os.path.abspath(filepath)

if __name__ == "__main__":
    from intent_analytics import InteractionAnalytics
    engine = InteractionAnalytics()
    csv_file = export_logs_to_csv(engine.sample_logs)
    json_file = export_logs_to_json(engine.sample_logs)
    print(f"Successfully exported logs:\n- CSV:  {csv_file}\n- JSON: {json_file}")
