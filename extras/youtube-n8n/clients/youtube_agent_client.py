import requests

BASE_URL = "http://127.0.0.1:5678"

def trigger_youtube_agents(topic: str, channel_id: str, timeout: int = 120) -> dict:
    res = requests.post(
        f"{BASE_URL}/webhook/youtube-agents",
        json={"topic": topic, "channelId": channel_id},
        timeout=timeout,
    )
    res.raise_for_status()
    return res.json()

def send_approval(job_id: str, action: str, comment_id: str | None = None) -> dict:
    res = requests.post(
        f"{BASE_URL}/webhook/youtube-approval",
        json={"job_id": job_id, "action": action, "comment_id": comment_id},
        timeout=30,
    )
    res.raise_for_status()
    return res.json()
