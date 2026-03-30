#!/usr/bin/env bash
# Lance le serveur Bomberman en mode développement.
# Usage : ./scripts/server.sh

set -euo pipefail

RED='\033[0;31m'; GREEN='\033[0;32m'; CYAN='\033[0;36m'; RESET='\033[0m'

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

echo -e "${CYAN}==> Bomberman — Serveur${RESET}"

if ! command -v mvn &>/dev/null; then
  echo -e "${RED}[ERREUR] mvn introuvable.${RESET}"
  exit 1
fi

PORT=8080
if ss -tlnp 2>/dev/null | grep -q ":${PORT}" || netstat -tlnp 2>/dev/null | grep -q ":${PORT}"; then
  echo -e "${RED}[ERREUR] Le port ${PORT} est déjà utilisé.${RESET}"
  echo -e "         Lancez : ${YELLOW}kill \$(ss -tlnp | grep :${PORT} | awk '{print \$NF}' | grep -oP 'pid=\K[0-9]+')${RESET}"
  exit 1
fi

echo -e "${GREEN}[*] Démarrage du serveur sur le port ${PORT}... (Ctrl+C pour arrêter)${RESET}\n"

mvn -f "${ROOT}/server/pom.xml" exec:java
