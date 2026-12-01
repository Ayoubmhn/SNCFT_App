# SNCFT Métro Sahel — Projet d'examen Développement Mobile 1

Application Android **Java / XML** (projet étudiant non officiel) pour la ligne Mahdia ↔ Sousse Bab Jedid (24 gares) :
**connexion obligatoire**, carnet de trajets payés avec un **wallet**. Comptes, trajets et opérations sont stockés dans une base **SQLite** locale.

## Ouvrir le projet
Android Studio › **Open** › dossier `MetroCarnet`, puis Sync Gradle.
Même modèle que le TP de révision : Gradle Kotlin DSL (`*.gradle.kts`, modèle par défaut d'Android Studio — le code de l'appli est 100 % Java), AGP 9.4.1, Gradle 9.6.0, compileSdk 37, minSdk 24, package `tn.eps.metrocarnet`.

## Architecture
```
app/src/main/java/tn/eps/metrocarnet/
  LoginActivity, InscriptionActivity      connexion / création de compte
  MainActivity                            accueil (statistiques, menu)
  TrajetActivity → RecapActivity          formulaire → récapitulatif + paiement
  CarnetActivity (+ adaptateur interne)   liste SQLite, modifier, supprimer
  WalletActivity (+ adaptateur interne)   recharges + historique
  TrajetDbHelper                          SQLiteOpenHelper (utilisateurs, trajets, operations)
  Trajet, Operation                       modèles
  Calcul                                  tarifs, durées, CO₂, formats (testé : CalculTest)
  Securite                                hachage du mot de passe (testé : SecuriteTest)
  Session                                 utilisateur connecté (SharedPreferences)
  IntentKeys                              clés EXTRA_ des Intent
```

## Correspondance avec les critères

| Critère | Où dans le projet |
|---|---|
| **1. Interfaces et navigation** | 7 activités : `LoginActivity` (lancement) / `InscriptionActivity` → `MainActivity` → `TrajetActivity` (formulaire) → `RecapActivity` (paiement) → `CarnetActivity` (liste), et `WalletActivity` (recharges + historique). Intent explicites avec extras (`IntentKeys`), retour par `finish()`. Intent implicites : site SNCFT, carte de la gare (`geo:`), SMS (`smsto:`), partage (`ACTION_SEND` + `createChooser`), avec `ouvrirExterne()` qui gère `ActivityNotFoundException`. |
| **2. Base SQLite** | `TrajetDbHelper` (SQLiteOpenHelper, version 3) : tables `utilisateurs` (email UNIQUE, mot de passe haché PBKDF2 + sel, jamais en clair), `trajets` et `operations`, ces deux dernières filtrées par `utilisateur_id` (le solde = `SUM` des opérations, jamais stocké). Paiement, modification et remboursement dans des transactions SQL (`beginTransaction`) : tout ou rien. Table `trajets` : `_id` AUTOINCREMENT, montant en **millimes entiers**, date ISO pour trier du plus récent au plus ancien. Ajout, modification par identifiant, suppression avec confirmation (`AlertDialog`), total en `SUM()`. Les données restent après fermeture/réouverture. |
| **3. Qualité des interfaces** | `ConstraintLayout` dans un `ScrollView` pour les formulaires, ressources centralisées (`strings`, `colors`, `dimens`, `styles`), `bg_champ` (shape), `bg_bouton` (selector pressé/défaut), icônes vectorielles, libellés `labelFor`, erreurs `setError()`, liste vide via `setEmptyView()`. |

## Connexion
- Au lancement : écran de connexion. Sans session, chaque écran protégé renvoie vers la connexion (`Session.exiger`).
- Session gardée dans les SharedPreferences (identifiant + nom, jamais le mot de passe) jusqu'à la déconnexion (icône en haut de l'accueil).
- Erreur volontairement vague : « Email ou mot de passe incorrect ».
- Inscription : nom ≥ 2 caractères, email valide et unique, mot de passe ≥ 8 caractères avec une lettre et un chiffre, confirmation identique.

## Règles métier (`Calcul.java`, testées dans `CalculTest`)
- Gares parcourues = écart entre les positions dans `@array/gares`.
- Tarif : 1–3 gares = 0,700 DT · 4–7 = 1,200 DT · 8 et plus = 1,800 DT ; × 2 pour un aller-retour.
- Durée ≈ 4,9 min par gare · CO₂ évité ≈ 0,28 kg par gare et par trajet.
- Conseil : comparaison avec l'abonnement étudiant mensuel (24,500 DT).

## Parcours de test (captures dans `captures/`)
1. Lancement : écran de connexion. Se connecter sans compte → « Email ou mot de passe incorrect ».
1. Créer un compte (mot de passe « abc » refusé, confirmation différente refusée) → accueil « Bonjour, … ».
1. Se déconnecter, créer un 2e compte : son carnet et son wallet sont vides (données séparées). Se reconnecter au 1er : tout est là.
1. Premier lancement : l'accueil affiche 0,000 DT et le wallet 0,000 DT.
1. Wallet : saisir « 0 » ou « 1,2345 » → erreur ; recharger +20 DT (D17) puis 10 DT (Flouci) → solde 30,000 DT, historique à jour.
1. Un trajet plus cher que le solde affiche « Solde insuffisant » et le bouton « Recharger le wallet ».
2. Nouveau trajet Sayada → La Faculté, aller-retour → récapitulatif : 5 gares, 1,200 DT × 2 = **2,400 DT**, ≈ 25 min.
3. Contrôles : même gare au départ et à l'arrivée, type non coché, téléphone « 22 45 » avec le Switch activé → refus et message d'erreur.
4. Payer et enregistrer → le wallet est débité, la liste s'ouvre, actualisée. Ajouter Monastir → Sousse Bab Jedid aller simple (**1,200 DT**) et Sayada → Mahdia aller-retour (**3,600 DT**) : le total vaut **7,200 DT**.
5. Modifier une ligne : formulaire prérempli, mise à jour par `_id`, toujours 3 lignes.
6. Supprimer → Annuler (liste intacte), puis Supprimer (seule la ligne choisie disparaît, son prix est remboursé sur le wallet). Modifier un trajet ne débite ou ne rembourse que la différence de prix.
7. Fermer et relancer l'application : les trajets sont toujours là. Tout supprimer : 0,000 DT et l'écran « Aucun trajet enregistré ».
