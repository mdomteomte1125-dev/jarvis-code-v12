#!/data/data/com.termux/files/usr/bin/bash
set -e
pkg update && pkg upgrade -y
pkg install nodejs-lts -y
npm install -g n8n
echo "Setup complete! Run ./termux/start_n8n.sh to start n8n on http://127.0.0.1:5678"
