# Course Script: CI/CD for Android Unit and UI Tests

**Project:** `AndroidTestingCh10`  
**Platform:** GitHub and GitHub Actions  
**Goal:** Create a repository and a workflow that checks every pull request with JVM unit tests and emulator-based UI tests.

This is a teaching guide. Follow the steps during class to create the repository and
the workflow. This document does not publish the project or install a workflow by itself.
The existing shell script is optional; the workflow below calls Gradle directly.

## Learning Outcomes

- Publish an existing Android project to GitHub without committing local files or secrets.
- Explain workflows, events, jobs, runners, steps, and artifacts.
- Run JVM tests and instrumented UI tests in separate jobs.
- Download reports and investigate a failing check.
- Require passing tests before merging a pull request.

## Suggested Timeline

| Time | Activity |
| --- | --- |
| 0:00-0:15 | Explain CI/CD and identify the two test suites |
| 0:15-0:35 | Prepare files and publish the repository |
| 0:35-1:05 | Add and explain the testing workflow |
| 1:05-1:25 | Run CI, inspect logs, and download reports |
| 1:25-1:45 | Open a pull request and demonstrate a failing test |
| 1:45-2:00 | Configure required checks and discuss troubleshooting |

## 1. Understand What Runs

**Continuous Integration (CI)** builds and tests changes automatically. **Continuous
Delivery/Deployment (CD)** prepares or publishes releases after validation. This lesson
implements the testing stage of a CI/CD pipeline, not deployment to Google Play.

| Suite | Source directory | Gradle task | Emulator? |
| --- | --- | --- | --- |
| JVM unit tests, including Robolectric | `app/src/test/` | `:app:testDebugUnitTest` | No |
| Instrumented tests, including Compose UI/navigation | `app/src/androidTest/` | `:app:connectedDebugAndroidTest` | Yes |

Examples include `LoginValidatorTests`, `ShoppingCartTests`, and
`LoginScreenRoboelectricTests` on the JVM, plus `LoginScreenTests` and `AppRouterTests`
on a device. A UI test can run on the JVM with Robolectric; its source set and runner,
not just its name, determine where it runs.

Both jobs compile the app. A failure during compilation is a failed CI check even if
the test runner never starts. Filtering tests does not skip compilation of the other
test sources in that source set.

## 2. Check Prerequisites Locally

Use the project root, which contains `gradlew` and `settings.gradle.kts`.

- Install Git and authenticate with GitHub using your preferred Git credential manager or SSH.
- Use JDK 17, matching the Gradle daemon configuration.
- Install Android SDK Platform 37.1, matching the current `compileSdk`.
- Use the committed Gradle wrapper; do not install a separate Gradle version for CI.
- For local instrumented tests, start an emulator or connect an authorized device.

Run the JVM tests:

```bash
bash ./gradlew :app:testDebugUnitTest
```

Compile instrumented tests without needing a device:

```bash
bash ./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
```

With a device or emulator connected, run:

```bash
adb devices
bash ./gradlew :app:connectedDebugAndroidTest
```

Resolve baseline failures before uploading. The GitHub workflow will create its own
emulator; it does not connect to your local emulator.

## 3. Prepare the Repository

Review `.gitignore` before staging files. Ensure it ignores these patterns, adding any
that are missing:

```gitignore
.gradle/
.kotlin/
**/build/
local.properties
.DS_Store
*.jks
*.keystore
keystore.properties
```

Do not commit passwords, tokens, service-account credentials, signing keys, or the
machine-specific SDK path in `local.properties`. Ignoring a file does not untrack it
if it is already committed. Inspect the staged diff and remove accidentally staged
private files before committing. Rotate any credentials that were already published.

Commit the wrapper files: `gradlew`, `gradlew.bat`,
`gradle/wrapper/gradle-wrapper.jar`, and `gradle/wrapper/gradle-wrapper.properties`.
Do not ignore the entire `gradle/` directory.

On GitHub, create a new repository named **AndroidTestingCh10**. Choose the appropriate
visibility and leave README, license, and .gitignore initialization unchecked because
the local project already exists. Private repositories may have Actions usage charges
or limits; check your account or organization policy.

For a project that is not already a Git repository:

```bash
git init -b main
git add .
git status
git diff --cached --stat
git diff --cached
git commit -m "Initial Android testing project"
git remote add origin https://github.com/YOUR_USERNAME/AndroidTestingCh10.git
git push -u origin main
```

Replace `YOUR_USERNAME` with your GitHub username or organization. Do not put a token
in the remote URL. For an existing Git repository, skip initialization and the initial
commit, inspect `git remote -v`, and use the existing remote or intentionally configure
the new one. Do not overwrite an existing repository's history.

## 4. Create the Testing Workflow

Create `.github/workflows/android-tests.yml` at the repository root with the following
content. Use spaces, not tabs, in YAML.

```yaml
name: Android Tests

on:
  push:
    branches: [main]
  pull_request:
    branches: [main]
  workflow_dispatch:

permissions:
  contents: read

concurrency:
  group: android-tests-${{ github.workflow }}-${{ github.ref }}
  cancel-in-progress: true

jobs:
  unit-tests:
    name: Unit Tests
    runs-on: ubuntu-latest
    timeout-minutes: 30
    steps:
      - name: Check out source
        uses: actions/checkout@v6

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - name: Set up Android SDK
        uses: android-actions/setup-android@v4

      - name: Install compile SDK
        run: sdkmanager "platforms;android-37.1" "platform-tools"

      - name: Set up Gradle caching
        uses: gradle/actions/setup-gradle@v5

      - name: Run JVM unit tests
        run: bash ./gradlew --no-daemon --console=plain --stacktrace :app:testDebugUnitTest

      - name: Upload unit test reports
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: unit-test-reports
          path: |
            app/build/reports/tests/testDebugUnitTest/
            app/build/test-results/testDebugUnitTest/
          if-no-files-found: warn
          retention-days: 7

  ui-tests:
    name: UI Tests (API 35)
    runs-on: ubuntu-latest
    timeout-minutes: 45
    steps:
      - name: Check out source
        uses: actions/checkout@v6

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - name: Set up Android SDK
        uses: android-actions/setup-android@v4

      - name: Install compile SDK
        run: sdkmanager "platforms;android-37.1" "platform-tools"

      - name: Set up Gradle caching
        uses: gradle/actions/setup-gradle@v5

      - name: Enable KVM access
        run: |
          echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm4all.rules
          sudo udevadm control --reload-rules
          sudo udevadm trigger --name-match=kvm

      - name: Run instrumented UI tests
        uses: reactivecircus/android-emulator-runner@v2
        with:
          api-level: 35
          target: google_apis
          arch: x86_64
          disable-animations: true
          emulator-boot-timeout: 600
          script: bash ./gradlew --no-daemon --console=plain --stacktrace :app:connectedDebugAndroidTest

      - name: Upload UI test reports
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: ui-test-reports-api-35
          path: |
            app/build/reports/androidTests/connected/
            app/build/outputs/androidTest-results/connected/
          if-no-files-found: warn
          retention-days: 7
```

The workflow uses these choices intentionally:

- **Two independent jobs:** failures remain visible in both suites, and jobs can run in parallel.
- **SDK 37.1 for compilation, API 35 for execution:** compile SDK and emulator API need not match. API 35 exceeds this app's minimum API 26; add more device versions later for coverage.
- **Android setup:** installs command-line tools and accepts SDK licenses on the runner. Ensure your organization permits this license acceptance.
- **KVM:** enables hardware acceleration on GitHub-hosted Linux runners.
- **Gradle caching:** reuses downloaded dependencies; the wrapper still selects Gradle.
- **`bash ./gradlew`:** works even if the wrapper executable bit was lost during checkout.
- **`if: always()`:** attempts report upload after failures too. Compilation or emulator-startup failures may produce no test reports; inspect the job logs in that case.
- **No secrets or release signing:** debug tests do not need a Play Console account or signing credentials.

The example uses readable action version tags. For a hardened production repository,
pin reviewed actions to full commit SHAs and configure Dependabot to update them.
Use `pull_request`, not `pull_request_target`, to run untrusted pull request code.

## 5. Push and Inspect the First Run

After creating the workflow:

```bash
git add .github/workflows/android-tests.yml
git diff --cached
git commit -m "Add unit and UI test CI workflow"
git push
```

Open the repository's **Actions** tab and select **Android Tests**. The first run may
take longer because dependencies and emulator images are downloaded.

Check that **Unit Tests** and **UI Tests (API 35)** both finish successfully. Open each
job to inspect individual steps. Download the report artifacts from the workflow run
summary, extract them, and open their HTML reports locally. XML files can be consumed
by reporting tools; artifact upload alone does not publish individual test annotations.

To start another run manually, select **Run workflow** in Actions. The workflow must
exist on the default branch for manual dispatch to be available.

## 6. Exercise: Demonstrate a Failing Pull Request

1. Create a branch with `git switch -c exercise/failing-test`.
2. Change an expected value in an existing unit test so the assertion fails. Prefer a JUnit assertion such as `assertEquals`, which is not dependent on JVM assertion flags.
3. Commit the change and push with `git push -u origin exercise/failing-test`.
4. Open a pull request into `main` and inspect the failing **Unit Tests** check.
5. Download its reports and identify the test name, expected value, and actual value.
6. Correct the test, commit, and push again. Confirm the new checks pass.

Repeat with an instrumented UI assertion and inspect the UI report. Do not merge an
intentionally failing test, disable assertions, or mark test steps `continue-on-error`
to make the checks green.

## 7. Require Checks Before Merging

After the workflow has run at least once, open **Settings > Rules > Rulesets** and
create a branch ruleset targeting `main` (or use branch protection where available).

1. Require a pull request before merging.
2. Enable required status checks.
3. Select **Unit Tests** and **UI Tests (API 35)** from the reported checks.
4. Optionally require the branch to be up to date before merging.
5. Activate the ruleset and verify a failing check blocks a pull request.

Availability depends on repository visibility and your GitHub plan. Configure bypass
permissions deliberately. A workflow alone does not prevent merges; repository rules
enforce that policy. If the default branch is not `main`, update both event filters and
the ruleset target.

## 8. Troubleshooting

| Symptom | Check |
| --- | --- |
| Workflow never starts | File must be under `.github/workflows/` with a `.yml` or `.yaml` extension; check branch filters, Actions policy, and approval requirements for fork PRs. |
| YAML validation error | Use spaces and preserve indentation, especially `on`, `jobs`, `steps`, and multiline `path`/`run` values. |
| SDK platform not found | Run `sdkmanager --list`; verify `platforms;android-37.1` is available. If unavailable, provision the matching SDK or explicitly align the project/toolchain in a separate change; do not silently lower CI's SDK. |
| Java or Gradle startup failure | Confirm JDK 17 and the checked-in wrapper/daemon criteria; check toolchain download access. |
| Dependency download fails | Check repository availability, runner network access, and requested versions before blaming tests. |
| Emulator does not boot | Inspect emulator logs, KVM setup, runner architecture, disk space, and image availability. These settings target GitHub-hosted Ubuntu, not an arbitrary container runner. |
| UI assertion fails | Compare local device API, test credentials, navigation state, tags, and asynchronous work. Use Compose synchronization/idling rather than arbitrary sleeps. |
| No reports uploaded | Compilation or emulator startup may have failed before reports existed; read the first failed step. |
| Duplicate or stale runs | Concurrency cancels older runs for the same ref; PR runs and main-branch push runs intentionally both exist. |

Never add secrets to logs or upload the entire workspace as an artifact. If a secret
was committed, deleting it in a later commit does not remove it from history.

## Completion Checklist

- [ ] Repository contains source, Gradle configuration, and the complete wrapper.
- [ ] Local SDK paths, generated build outputs, and credentials are not committed.
- [ ] Workflow runs for pushes to `main`, pull requests into `main`, and manual dispatch.
- [ ] JVM tests run without an emulator.
- [ ] Instrumented UI tests run on the CI emulator.
- [ ] Both suites upload available reports even when tests fail.
- [ ] An intentionally failing pull request demonstrates the checks work.
- [ ] Required checks block merging failures, where supported by the repository plan.

## References

- [GitHub Actions workflow syntax](https://docs.github.com/en/actions/writing-workflows/workflow-syntax-for-github-actions)
- [Android SDK setup action](https://github.com/android-actions/setup-android)
- [Android Emulator Runner](https://github.com/ReactiveCircus/android-emulator-runner)
- [Gradle setup action](https://github.com/gradle/actions/tree/main/setup-gradle)