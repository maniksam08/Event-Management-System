#!/usr/bin/env bash
# Adds a few upcoming demo events through the public API (so every business rule still applies).
# Usage: API=http://localhost:8080 ADMIN_EMAIL=... ADMIN_PASSWORD=... scripts/seed-demo.sh
set -euo pipefail
API="${API:-http://localhost:8080}"

token=$(curl -sf "$API/api/auth/login" -H 'Content-Type: application/json' \
  -d "{\"email\":\"${ADMIN_EMAIL:?set ADMIN_EMAIL}\",\"password\":\"${ADMIN_PASSWORD:?set ADMIN_PASSWORD}\"}" \
  | sed -E 's/.*"token":"([^"]+)".*/\1/')

in_days() { date -u -d "+$1 days $2" +%Y-%m-%dT%H:%M:%SZ; }

add() { # code name venue category days time price seats
  curl -sf "$API/api/events" -H "Authorization: Bearer $token" -H 'Content-Type: application/json' -d @- >/dev/null <<JSON
{"code":"$1","name":"$2","venue":"$3","category":"$4","startsAt":"$(in_days "$5" "$6")","ticketPrice":$7,"seatsAvailable":$8}
JSON
  echo "added $2"
}

add ARIJIT-DEL "Arijit Singh Live" "Jawaharlal Nehru Stadium, Delhi" CONCERT 9 "14:00" 1499 420
add JAVA-SUM-27 "Java Summit 2027" "Bangalore International Exhibition Centre" CONFERENCE 21 "04:00" 4999 300
add IPL-FINAL "IPL Final" "Wankhede Stadium, Mumbai" SPORTS 4 "14:00" 2500 6
add MUGHAL-E "Mughal-e-Azam, the musical" "NMACC Grand Theatre, Mumbai" THEATRE 12 "13:30" 1200 0
add REACT-IND "React India" "Goa Marriott Resort" CONFERENCE 35 "04:30" 3500 180
add PRATEEK-PUN "Prateek Kuhad: Silhouettes" "Phoenix Marketcity, Pune" CONCERT 16 "14:30" 999 2
