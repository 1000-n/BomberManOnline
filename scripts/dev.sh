#!/usr/bin/env bash
# Lance serveur + client simultanément. Ctrl+C arrête les deux.
# Usage : ./scripts/dev.sh

set -euo pipefail

RED='\033[0;31m'; GREEN='\033[0;32m'; YELLOW='\033[1;33m'; CYAN='\033[0;36m'; RESET='\033[0m'

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

echo -e "${CYAN}╔══════════════════════════════════════╗${RESET}"
echo -e "${CYAN}║   Bomberman — Mode développement     ║${RESET}"
echo -e "${CYAN}╚══════════════════════════════════════╝${RESET}"
echo ""

if ! command -v mvn &>/dev/null; then
  echo -e "${RED}[ERREUR] mvn introuvable.${RESET}"; exit 1
fi

echo -e "${YELLOW}[1/3] Build complet (install)...${RESET}"
mvn -f "${ROOT}/pom.xml" install -DskipTests -q
echo -e "${GREEN}      OK${RESET}\n"

echo -e "${YELLOW}[2/3] Démarrage du serveur...${RESET}"
mvn -f "${ROOT}/server/pom.xml" exec:java \
    2>&1 | sed "s/^/$(printf "${CYAN}[server]${RESET}") /" &
SERVER_PID=$!
sleep 2

echo -e "${YELLOW}[3/3] Démarrage du client JavaFX...${RESET}\n"

cleanup() {
  echo -e "\n${RED}[dev] Arrêt...${RESET}"
  kill "${SERVER_PID}" 2>/dev/null || true
  wait "${SERVER_PID}" 2>/dev/null || true
}
trap cleanup EXIT INT TERM

mvn -f "${ROOT}/client/pom.xml" org.openjfx:javafx-maven-plugin:0.0.8:run \
    2>&1 | sed "s/^/$(printf "${GREEN}[client]${RESET}") /"
