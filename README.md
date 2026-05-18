# ProjetAndroid

Ce projet contient maintenant :

- un serveur C qui lit les CSV et garde la connexion ouverte jusqu'au `QUIT`
- un client CLI Java refactorise en classes separees
- une application Android Studio qui reutilise le meme code reseau Java

## Protocole

Le protocole reseau est line-based :

- `GET|RT1FI`
- `MARK|RT1FI|4947|PRESENT`
- `QUIT`

Le serveur repond avec :

- `BEGIN|RT1FI`
- `STUDENT|4947|Ahmed|AON|UNKNOWN`
- `END`
- `OK|...`
- `ERROR|...`

## Compiler le serveur et le CLI

Sous Windows depuis la racine du projet :

```powershell
gcc "multipleServerSocket.c" -lws2_32 -o "build\serveur.exe"
javac -d "build\cli-classes" "ClientConsole.java" "shared\src\main\java\projetandroid\shared\AttendanceStatus.java" "shared\src\main\java\projetandroid\shared\Student.java" "shared\src\main\java\projetandroid\shared\StudentDirectoryClient.java" "cli\src\main\java\projetandroid\cli\ConsoleController.java" "cli\src\main\java\projetandroid\cli\ConsoleApp.java"
```

## Lancer le serveur

Le port n'est plus hardcode.

```powershell
build\serveur.exe 5001
```

## Lancer le client CLI

```powershell
java -cp "build\cli-classes" ClientConsole localhost 5001
```

Commandes CLI :

- `p 1` marque le premier etudiant present
- `a 1` marque le premier etudiant absent
- `g` change de groupe
- `q` quitte proprement

## Android Studio

Le projet Android est dans `app/` avec un code partage dans `shared/`.

- ouvrir la racine du dossier dans Android Studio Ladybug
- laisser Android Studio finir le SDK setup si necessaire
- lancer l'application sur un profil `Nexus 5`

## Nexus 5 / emulateur

Pour un emulateur Android, le serveur local du PC doit etre joint via :

- hote : `10.0.2.2`
- port : `5001` ou le port choisi au demarrage du serveur

Dans l'app Android, les champs par defaut sont deja prepares pour ce cas.
