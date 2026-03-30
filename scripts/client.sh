#!/usr/bin/env bash
# Lance le client JavaFX Bomberman en mode développement.
# Usage : ./scripts/client.sh

set -euo pipefail

RED='\033[0;31m'; GREEN='\033[0;32m'; CYAN='\033[0;36m'; RESET='\033[0m'

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

echo -e "${CYAN}==> Bomberman — Client JavaFX${RESET}"

if ! command -v mvn &>/dev/null; then
  echo -e "${RED}[ERREUR] mvn introuvable.${RESET}"
  exit 1
fi

echo -e "${GREEN}[*] Lancement du client... (Ctrl+C pour arrêter)${RESET}\n"

mvn -f "${ROOT}/client/pom.xml" org.openjfx:javafx-maven-plugin:0.0.8:run
