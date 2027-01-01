# MeetMe Android

L’interface Compose utilise Navigation 3, des ViewModels et des repositories Koin. Elle couvre l’authentification, la découverte, les favoris, les préférences et les conversations avec les personnages IA.

Ouvrez ce dossier dans Android Studio avec JDK 21 et Android SDK 36. Lancez le backend selon le [README principal](../README.md) puis exécutez `app` sur un émulateur. L’adresse par défaut `http://10.0.2.2:8080` peut être remplacée avec `-PmeetmeApiUrl=https://votre-hote`.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
.\gradlew.bat :app:installDebug
```

La propriété `-PmeetmeValidationInstall=true` applique un suffixe à l’identifiant de la build debug pour l’installer à côté de l’application normale. Les deux installations ont des sessions distinctes. L’identifiant normal reste `fr.unica.miage.komeet`.
