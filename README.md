# Sync carte de fidélité — Google Play

Application Android de Sync 30 Numérique, gratuite, hors ligne, sans compte et sans publicité. Scan ZXing, import image, saisie manuelle, favoris, affichage lumineux, sauvegarde JSON et thèmes original, clair et sombre.

## Distribution
Cette branche `google-play` est réservée à la version publique : `com.sync30.cartesfidelite`, minSdk 24, targetSdk 36. Les mises à jour de cette version passent uniquement par Google Play. Ne pas modifier le package ou la signature après publication. La version personnelle est indépendante ; ne pas la désinstaller pour installer la version publique.

## Signature et validation
Le Gradle lit SYNC_KEYSTORE, SYNC_STORE_PASSWORD, SYNC_KEY_ALIAS et SYNC_KEY_PASSWORD. Conserver la clé d’import permanente dans un coffre sécurisé et utiliser les secrets GitHub Actions (dont SYNC_KEYSTORE_BASE64 si le workflow le prévoit). Ne jamais committer une clé ou un mot de passe. Avant import Play Console, vérifier le certificat, le package, le versionCode croissant et le manifeste final de l’AAB signé. Un build réussi ne prouve ni signature permanente ni publication.

## Confidentialité
Les cartes restent dans l’espace privé de l’application. La caméra est utilisée pour le scan ; les images importées sont traitées localement. Les sauvegardes JSON sont non chiffrées : conserver ces fichiers en lieu sûr. La version publique ne nécessite pas Internet, n’intègre pas de SDK publicitaire et n’installe pas de mise à jour externe. Le lien vers la politique ouvre le navigateur à la demande de l’utilisateur.

Politique : https://sync30.pntr.dev/confidentialite/cartes-fidelite.html
