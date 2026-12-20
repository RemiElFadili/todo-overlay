TODO OVERLAY (Fabric, Minecraft 26.2) - premiere version, NON TESTEE

CONSTRUIRE
1. Installe Java 25 (JDK) et Gradle (9.x recent).
2. Dans ce dossier : gradle wrapper      (cree gradlew une seule fois)
3. ./gradlew build   (Windows : gradlew.bat build)
4. Le mod est dans build/libs/todo-overlay-0.1.0.jar -> mets-le dans le dossier mods
   (avec Fabric API 0.152.0+ pour la 26.2).
Si le build echoue, envoie-moi l'erreur complete.

VERSIONS : verifie loader_version / fabric_api_version dans gradle.properties
sur https://fabricmc.net/develop et corrige si besoin.

UTILISATION
/todo                 aide
/todo done <tache>    marque une tache comme faite (puzzler, fetchur, commissions, experiments)
/todo reset <tache|all>
/todo pos <x> <y>     deplace l'overlay
/todo toggle | /todo hidedone
/todo debug           affiche les messages utiles pour regler les motifs
/todo tab             affiche les lignes de la tablist (Cookie / Godpot)
/todo reload          recharge config/todooverlay.json

CONFIG : config/todooverlay.json (motifs regex, regles de reset, nombre d'actions par tache).
Les motifs de chat par defaut sont des SUPPOSITIONS : utilise /todo debug puis adapte-les.
