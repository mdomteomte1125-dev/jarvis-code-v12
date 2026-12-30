# YouTube 5-Agent Automation Bundle (v2 - Complete)

এই আপডেটেড জিপ ফাইলে আপনার ৫-এজেন্ট ইউটিউব অটোমেশনের জন্য প্রয়োজনীয় **সবকিছু** এক জায়গায় সাজিয়ে দেওয়া হয়েছে।

## ফোল্ডার কাঠামো
- `agents/` — ৫টি এজেন্টের আলাদা JSON কনফিগারেশন (System Prompt, Tools ও Output Schema সহ)
- `workflows/` — ৩টি রেডি-টু-ইমপোর্ট n8n ওয়ার্কফ্লো:
  1. `youtube_agents_workflow.json` (মূল Anthropic ওয়ার্কফ্লো)
  2. `youtube_agents_workflow_gemini_free.json` (ফ্রি Google Gemini API টিয়ার ভার্সন)
  3. `youtube_approval_webhook_workflow.json` (`/webhook/youtube-approval` Approve/Reject রাউট)
- `clients/` — ৬টি ভাষার অ্যাপ ক্লায়েন্ট কোড (`Kotlin`, `Java`, `Flutter/Dart`, `TypeScript`, `JavaScript`, `Python`)
- `termux/` — অ্যান্ড্রয়েড Termux ইনস্টল (`setup_termux_n8n.sh`) ও চালু (`start_n8n.sh`) স্ক্রিপ্ট
- `android/` — `AndroidManifest_snippet.xml` এবং `network_security_config.xml` (লোকাল `127.0.0.1` HTTP কলের জন্য)
- `examples/` — `sample_payload.json` (টেস্টিং পে-লোড ও রেসপন্স নমুনা)
- `.env.example` — প্রয়োজনীয় API Key ও ID-গুলোর টেমপ্লেট

## দ্রুত শুরু করার নিয়ম
1. **Termux সেটআপ (অ্যান্ড্রয়েড ফোনে):**
   ```bash
   chmod +x termux/*.sh
   ./termux/setup_termux_n8n.sh
   ./termux/start_n8n.sh
   ```
2. **n8n ওয়ার্কফ্লো ইমপোর্ট:** Chrome-এ `http://localhost:5678` খুলে `workflows/` ফোল্ডার থেকে আপনার পছন্দের ওয়ার্কফ্লো এবং `youtube_approval_webhook_workflow.json` ইমপোর্ট করুন।
3. **Android অ্যাপ সেটআপ:** `android/` ফোল্ডারের XML সেটিংস এবং `clients/` ফোল্ডার থেকে আপনার অ্যাপের ভাষার ফাইলটি প্রোজেক্টে যুক্ত করুন।
