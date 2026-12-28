# Contributing to DevLab Network Toolkit

Thank you for your interest in contributing to **DevLab Network Toolkit** (v1.1.3)!

## Development Setup

1. Fork the repository and clone your fork:
   ```bash
   git clone https://github.com/<your-username>/DevLabNetworkToolkit.git
   cd DevLabNetworkToolkit
   cp local.properties.example local.properties
   ```
2. Open the project in Android Studio (or use Gradle from the CLI with JDK 21 and Android SDK 36).
3. Run the unit test suite before making changes:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

## Guidelines

- **Keep it lightweight and offline-friendly:** Avoid adding heavy third-party SDKs, telemetry, or unnecessary permissions.
- **Code style:** Follow standard Kotlin conventions and Jetpack Compose / Material 3 patterns used in `app/src/main/java/ovh/devlabstudy/devlabnetworktoolkit/`.
- **Localization:** Prefer extracting user-facing strings into `app/src/main/res/values/strings.xml` so the app remains easy to translate.
- **Tests:** Add or update unit tests in `app/src/test/` for any new logic or bug fixes.
- **Secrets:** Never commit `local.properties`, keystores, or Supabase `service_role` keys.

## Submitting a Pull Request

1. Create a descriptive branch (`feat/dns-mx-records`, `fix/lan-scanner-timeout`, etc.).
2. Ensure `./gradlew :app:testDebugUnitTest` passes cleanly.
3. Open a Pull Request with a clear summary of what changed and why.

## Reporting Bugs & Requesting Features

Please use the GitHub [Issue Templates](../../issues/new/choose) to report bugs or propose new tools and improvements.

## License

By contributing, you agree that your contributions will be licensed under the **MIT License**. See [`LICENSE`](./LICENSE) for details.
