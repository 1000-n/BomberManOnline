#!/usr/bin/env bash
# Compile et installe tous les modules dans le repo Maven local.
# À lancer une fois au démarrage, ou après chaque modification de common/.
#
# Usage : ./scripts/build.sh

set -euo pipefail

RED='\033[0;31m'; GREEN='\033[0;32m'; CYAN='\033[0;36m'; RESET='\033[0m'

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

echo -e "${CYAN}==> Bomberman — Build complet${RESET}"

if ! command -v mvn &>/dev/null; then
  echo -e "${RED}[ERREUR] mvn introuvable.${RESET}"
  exit 1
fi

mvn -f "${ROOT}/pom.xml" install -DskipTests

echo -e "\n${GREEN}[OK] Build terminé. Vous pouvez lancer Server et Client.${RESET}"
