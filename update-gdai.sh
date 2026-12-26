#!/data/data/com.termux/files/usr/bin/bash
cd ~/GD-AI
RUN_ID=$(gh run list --workflow="Build GD-AI APK" --status=success --limit=1 --json databaseId -q '.[0].databaseId')
echo "Downloading latest APK from Run ID: $RUN_ID"
rm -rf ~/storage/downloads/GD-AI-latest
gh run download "$RUN_ID" -n GD-AI-APK -D ~/storage/downloads/GD-AI-latest
termux-open ~/storage/downloads/GD-AI-latest/app-debug.apk
