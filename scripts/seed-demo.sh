#!/usr/bin/env bash
# Adds a few upcoming demo events through the public API (so every business rule still applies).
# Usage: API=http://localhost:8080 ADMIN_EMAIL=... ADMIN_PASSWORD=... scripts/seed-demo.sh
set -euo pipefail
API="${API:-http://localhost:8080}"

token=$(curl -sf "$API/api/auth/login" -H 'Content-Type: application/json' \
  -d "{\"email\":\"${ADMIN_EMAIL:?set ADMIN_EMAIL}\",\"password\":\"${ADMIN_PASSWORD:?set ADMIN_PASSWORD}\"}" \
  | sed -E 's/.*"token":"([^"]+)".*/\1/')

# The venue's calendar date N days from now, followed by a venue wall-clock time.
venue_time() { echo "$(TZ="$1" date -d "+$2 days" +%Y-%m-%d)T$3"; }

add() { # code name venue category venue-zone days venue-time price seats
  curl -sf "$API/api/events" -H "Authorization: Bearer $token" -H 'Content-Type: application/json' -d @- >/dev/null <<JSON
{"code":"$1","name":"$2","venue":"$3","category":"$4","timeZone":"$5","localStartsAt":"$(venue_time "$5" "$6" "$7")","ticketPrice":$8,"seatsAvailable":$9}
JSON
  echo "added $2"
}

IN=Asia/Kolkata
add ARIJIT-DEL "Arijit Singh Live" "Jawaharlal Nehru Stadium, Delhi" CONCERT $IN 9 "19:30" 1499 420
add JAVA-SUM-27 "Java Summit 2027" "Bangalore International Exhibition Centre" CONFERENCE $IN 21 "09:30" 4999 300
add IPL-FINAL "IPL Final" "Wankhede Stadium, Mumbai" SPORTS $IN 4 "19:30" 2500 6
add MUGHAL-E "Mughal-e-Azam, the musical" "NMACC Grand Theatre, Mumbai" THEATRE $IN 12 "19:00" 1200 0
add SG-JAZZ "Singapore Jazz Night" "Esplanade Concert Hall, Singapore" CONCERT Asia/Singapore 35 "20:00" 3500 180
add PRATEEK-PUN "Prateek Kuhad: Silhouettes" "Phoenix Marketcity, Pune" CONCERT $IN 16 "20:00" 999 2
