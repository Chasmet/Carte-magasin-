# Sync carte de fidélité

Application Android Java gratuite, hors ligne, sans compte et sans publicité. Scan ZXing, import image, saisie manuelle, favoris, affichage lumineux, sauvegarde JSON.

## Test
GitHub Actions compile un APK debug réel et l'ajoute aux Artifacts. Le certificat debug du runner n'est pas permanent : ne pas utiliser ce canal pour des mises à jour de production. Exporter les cartes avant une réinstallation.

## SkillMajAuto
Pour les Releases stables, configurer une seule fois les secrets GitHub Actions SYNC_KEYSTORE_BASE64, SYNC_STORE_PASSWORD, SYNC_KEY_ALIAS et SYNC_KEY_PASSWORD avec un keystore permanent, jamais dans le dépôt. Le workflow publie un APK signé avec code de version croissant. Le vérificateur intégré contrôle package, version, certificat et SHA-256 si fourni par GitHub. Vérification au retour dans l'application, au plus toutes les 15 minutes. Pas de tâche en arrière-plan dans cette version.

## Google Play
Aucune publication prévue avant validation de l'utilisateur. Avant publication, adapter le niveau SDK aux exigences applicables, retirer l'installateur externe et préparer un AAB signé pour Google Play.

## Confidentialité
Les données sont stockées dans l'espace privé de l'application. L'export JSON est non chiffré. La caméra est utilisée pour le scan ; les images importées sont traitées localement. Internet sert aux mises à jour GitHub. Aucun SDK publicitaire.
