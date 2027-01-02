# Contributing

Thanks for your interest in Awd Disposable Mail (Android).

## Reporting bugs

Open an issue with the app version, your phone model and Android version,
the steps to reproduce the problem, and a screenshot if it helps. Please
do not include your server password, tokens, or private email content.

## Pull requests

1. Fork the repository and create a branch from `main`.
2. Keep changes focused. Match the existing Kotlin and Compose style.
3. Run the unit tests before opening the pull request:

   ```bash
   ./gradlew testDebugUnitTest assembleDebug --no-daemon
   ```

4. Describe what changed and why in the pull request.

Please keep secrets, keystores, server addresses, and compiled APKs out
of Git commits.
