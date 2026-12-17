# 0 — Diapason + Métronome

Petite application Android en Kotlin, pensée comme support d'apprentissage :
un **diapason** (La 440 Hz en continu) et un **métronome** (40 à 208 bpm),
**utilisables en même temps**, sur un seul écran.

- Aucune permission demandée (ni réseau, ni micro, ni fichiers).
- Aucune bibliothèque externe : pas de Compose, pas d'AndroidX.
  L'interface utilise les vues natives d'Android, construites en code.
- Tout le code tient dans un seul fichier Kotlin commenté en français :
  `app/src/main/java/org/fouad/diapason/MainActivity.kt`
- Android 8.0 (API 26) et plus récent.

## Ce que fait l'application

### Diapason
Un bouton marche/arrêt joue un La 440 Hz en continu. Le son est une
sinusoïde fabriquée échantillon par échantillon, avec un fondu d'entrée
et de sortie pour éviter les « clics » au démarrage et à l'arrêt.

### Métronome
Un bouton marche/arrêt, un tempo réglable de 40 à 208 bpm par boutons
− / + ou par curseur (modifiable pendant que ça joue). Clic audible à
chaque temps, accent plus aigu et plus fort sur le premier temps d'une
mesure de 4, voyant qui clignote au temps (rouge sur le premier).
Le rythme est tenu par un fil d'exécution dédié qui vise chaque temps
à la nanoseconde près, plutôt que par un minuteur approximatif.

Les deux fonctions ont chacune leur fil et leur sortie audio : on peut
donc accorder sa voix au diapason pendant que le métronome bat la mesure.

## Comment le projet est structuré

```
0-diapason-metronome/
├── settings.gradle.kts        Où Gradle cherche les outils
├── build.gradle.kts           Versions des plugins (AGP, Kotlin)
├── gradle.properties          Réglages Gradle
├── app/
│   ├── build.gradle.kts       Configuration de l'APK (versions, SDK)
│   └── src/main/
│       ├── AndroidManifest.xml   Carte d'identité de l'app, zéro permission
│       └── java/org/fouad/diapason/
│           └── MainActivity.kt   Tout le code : écran, diapason, métronome
└── .github/workflows/
    └── compiler-apk.yml       Compilation automatique sur GitHub
```

Versions utilisées : Gradle 8.9, Android Gradle Plugin 8.5.2,
Kotlin 2.0.21, JDK 17, compileSdk / targetSdk 35, minSdk 26.

## Comment compiler

### En ligne, avec GitHub Actions (méthode de ce dépôt)
À chaque envoi de code sur la branche `main`, le workflow
`.github/workflows/compiler-apk.yml` compile l'APK sur les serveurs de
GitHub et la publie dans la **release v0.1** du dépôt. Rien à installer
sur son ordinateur.

### Sur son ordinateur
Avec Android Studio, ou en ligne de commande avec un JDK 17, Gradle 8.9
et le SDK Android 35 installés :

```
gradle :app:assembleDebug
```

L'APK produite se trouve dans
`app/build/outputs/apk/debug/app-debug.apk`.

## Comment installer l'APK

1. Télécharger `diapason-metronome-0.1.apk` depuis la release v0.1.
2. L'ouvrir sur le téléphone Android et accepter l'installation
   (Android peut demander d'autoriser l'installation depuis le
   navigateur ou le gestionnaire de fichiers).
3. L'application « Diapason Métronome » apparaît dans la liste des apps.

C'est une APK *debug*, signée avec la clé de débogage : parfaite pour
tester et pour la classe, pas pour publier sur le Play Store.

## Idées d'évolution (exercices pour les élèves)

1. **Autres notes de diapason** : Do, Ré, Mi… et les 12 notes, en
   calculant la fréquence depuis le La 440.
2. **Autres mesures** : 3/4, 6/8, accent réglable ou désactivable.
3. **Tap tempo** : toucher l'écran en rythme pour régler le tempo.
4. **Mémoire des réglages** : retrouver le tempo au redémarrage.
5. **Éditeur de texte** : le prochain mini-projet — zone de texte plein
   écran, sauvegarde automatique, compteur de mots.
6. **Analyse et optimisation** : mesurer la taille de l'APK, le nombre
   de lignes, comparer avec une version Compose, chercher ce qui peut
   être simplifié sans perdre de fonction.
