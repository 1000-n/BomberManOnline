# MEMORY — SAÉ 4 Bomberman
## Base de connaissances partagée — Équipe `ajqmgabb`

> Mettre à jour ce fichier à chaque décision d'architecture ou découverte importante.
> C'est la **source de vérité** de l'équipe. En cas de doute, consulter ce fichier d'abord.

---

## État du projet

| Module | État | Responsable |
|---|---|---|
| `common` — Modèle | non commencé | — |
| `common` — Protocole binaire | non commencé | — |
| `common` — DTOs | non commencé | — |
| `common` — Logger | non commencé | — |
| `common` — Génération labyrinthe | non commencé | — |
| `server` — Socket / ClientHandler | non commencé | — |
| `server` — Lobbies | non commencé | — |
| `server` — Boucle de jeu | non commencé | — |
| `server` — IA | non commencé | — |
| `client` — NetworkManager | non commencé | — |
| `client` — Vues FXML | non commencé | — |
| `client` — Animations / Canvas | non commencé | — |
| `client` — Threshold | non commencé | — |

---

## Décisions d'architecture

### Décisions prises
*(Ajouter ici les décisions validées par l'équipe)*

- **Groupe Maven** : `fr.sae2026.s4.ajqmgabb`
- **Structure** : projet Maven multi-modules (`common`, `server`, `client`)
- **Java** : version 26 (configurée dans `pom.xml`)

### Décisions en attente
- Format de sérialisation binaire : `ObjectOutputStream` natif Java ou format custom ?
- Port TCP par défaut du serveur ?
- Taille de grille par défaut (mode hors ligne) ?
- Nombre max de joueurs par salon ?

---

## Patterns — Décisions finales

| Pattern | Classe(s) cible(s) | Décidé ? |
|---|---|---|
| Singleton | `Logger`, `NetworkManager` | oui (sujet) |
| Fabrique | `MazeFactory` | oui (sujet) |
| Observateur | `NetworkManager` → contrôleurs | oui (sujet) |
| Commande | Routage messages serveur | oui (sujet) |
| Chaîne de responsabilité | `Logger` (fichiers) | oui (extension) |
| Décorateur | Entités client vs serveur | à confirmer |

---

## Protocole réseau — Structure des messages

*(À remplir quand le protocole est défini)*

### Types de messages TCP envisagés
- `JOIN_LOBBY` — rejoindre un salon
- `LOBBY_LIST` — liste des salons (serveur → client)
- `LOBBY_UPDATE` — mise à jour du nombre de joueurs dans un salon
- `PLAYER_READY` — le joueur indique être prêt
- `CHAT_MESSAGE` — message de chat
- `GAME_INIT` — initialisation de la partie (carte + positions)
- `GAME_INIT_ACK` — accusé de réception de l'initialisation
- `PLAYER_MOVE` — déplacement d'un joueur
- `BOMB_PLACE` — pose d'une bombe
- `BOMB_EXPLODE` — explosion d'une bombe
- `PLAYER_DEATH` — mort d'un joueur
- `GAME_STATE` — état global de la partie (broadcast périodique)
- `GAME_OVER` — fin de partie

### Types de messages UDP envisagés *(extension)*
- `POSITION_UPDATE` — coordonnées x/y d'un joueur (avec numéro de frame)

---

## Modèle de données — Entités principales

*(À affiner lors de l'implémentation)*

```
Player      : id, pseudo, x, y, hp, bombCount, maxBombs, alive
Bomb        : id, ownerId, x, y, timer, explosionRadius
Explosion   : id, cellsAffected[], duration
Cell        : x, y, type (FLOOR / WALL / DESTRUCTIBLE_WALL)
Maze        : width, height, cells[][], players[], bombs[], explosions[]
Lobby       : id, name, players[], maxPlayers, state (PENDING/STARTED/FULL)
```

---

## Génération de labyrinthe

Deux algorithmes requis (sujet) :

1. **Exploration exhaustive** (DFS) : parcours en profondeur depuis une case de départ, marque les cases visitées, casse les murs vers des cases non visitées aléatoirement.
2. **Fusion aléatoire de chemin** (Kruskal / Union-Find) : chaque case est un ensemble séparé, on fusionne aléatoirement des cases adjacentes jusqu'à n'avoir qu'un seul ensemble.

Les deux sont instanciés via `MazeFactory` (pattern Fabrique).

---

## Intelligence Artificielle

Trois stratégies à implémenter (minimum) :

1. **Aggressive** : se rapproche des ennemis et pose des bombes dès que possible, même au risque de mourir.
2. **Survie** : évite les zones dangereuses, ne pose des bombes que si une échappatoire est garantie.
3. **Équilibrée** : compromis entre attaque et survie, adapte son comportement selon le contexte (nombre de joueurs restants, HP, etc.).

*(Bonus : réseau de neurones avec algorithme génétique — section 11 du sujet)*

---

## Gotchas & pièges connus

- **ConcurrentModificationException** : toujours protéger la liste de `ClientHandler` avec `synchronized` ou `Collections.synchronizedList`.
- **Thread JavaFX** : ne jamais faire d'opération réseau sur l'Application Thread. Utiliser `Platform.runLater()` pour mettre à jour l'UI depuis un autre thread.
- **ACK timeout** : le mécanisme d'ACK au démarrage de partie doit avoir un timeout pour ne pas bloquer indéfiniment si un client est lent.
- **UDP hors-ordre** : toujours vérifier le numéro de frame UDP avant d'appliquer une mise à jour de position.
- **finally** : toute socket doit être fermée dans un bloc `finally`.
- **Lobby plein ou déjà commencé** : refuser la connexion et envoyer un message d'erreur au client.

---

## Ressources & Assets

Assets disponibles sur eCampus (à télécharger) :
- `Characters/` : ~30 dossiers de sprites de personnages (animations de déplacement)
- `Ground/` : sprites de sol
- `Walls/` : sprites de murs
- `Bomb/` : sprites bombe et collectible bombe
- `Explosions/` : sprites d'explosion

---

## Liens utiles

- Sujet complet : `SAE_4_2026.pdf` (à la racine du repo)
- Dépôt GitLab du groupe : *(à renseigner)*
- Dépôt eCampus : assets + consignes de rendu

---

## Rendu attendu

- Code sur **GitLab** du groupe
- **Diagramme UML** de l'architecture
- **Rapport** détaillant les patterns de conception (eCampus)
- **Soutenance orale** : jeudi après-midi
