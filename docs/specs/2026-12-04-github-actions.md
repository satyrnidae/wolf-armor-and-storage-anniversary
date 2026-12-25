# GitHub Actions: build, test and release

Status: draft. Scope: 3 workflow files, the version rule in Gradle, the release checks. Related specs:
`2026-12-04-multiloader.md` and `2026-12-04-gametests.md`.

## Goal

GitHub Actions builds and tests each change, and publishes a release when a person pushes a version tag.

- Each push and each pull request runs the build and the tests of both loaders.
- A tag in the form `vX`, `vX.Y` or `vX.Y.Z` makes a GitHub Release with the jars and the resource pack.
- The release version comes from the tag. No file in the repository holds a second copy of it.

## Rules

- Every commit and every tag is signed (project rule). The release job refuses a tag that GitHub does not mark as
  verified.
- The release job runs only for a tag. A pull request never gets write access or secrets.
- The workflows use a Java 25 Temurin JDK, as the build does.
- A workflow does not push commits.

## Now

No `.github` folder exists. The repository has 33 commits and no tag. `gradle.properties` holds `version=0.1.0`. The
build makes a jar and a resource pack zip with that version. The only checks are `./gradlew build` and its JUnit tests.

## Design

### 1. The version rule

The tag pattern is `v` plus 1, 2 or 3 numbers that are separated by dots.

```
^v[0-9]+(\.[0-9]+){0,2}$
```

- GitHub tag filters use globs and cannot say "optional". The workflow lists 3 globs: `v[0-9]*`, then checks the exact
  pattern in the first step. A tag that does not match makes the job fail with a clear message.
- The release version is the tag without the `v`. The build gets it as `-Pversion=<value>`. For a build that is not a
  release, the version is the `gradle.properties` value with the short commit hash: `0.1.0+abc1234`.
- Fabric and NeoForge want a version with 3 parts. The build pads the version with zeros. Tag `v2` becomes `2.0.0` in
  the metadata and in the jar names. The release title keeps the tag (`v2`).
- The jar names are `wolfarmor-fabric-<version>.jar`, `wolfarmor-neoforge-<version>.jar` and
  `wolfarmor-resourcepack-<version>.zip`.
- The Minecraft version is in the jar metadata and in the release notes, not in the file name.

### 2. `build.yml`: each push and pull request

Triggers: `push` to `main` and `pull_request`. Concurrency: cancel the run that is older for the same ref.

Jobs (the first job feeds the others):

1. `build`
   - Check out. Set up Java 25 and Gradle (`gradle/actions/setup-gradle`, with the cache).
   - `./gradlew build`. This compiles `common`, `fabric` and `neoforge`, runs JUnit, runs the Fabric and the NeoForge
     server game tests, and builds the jars and the resource pack.
   - Upload the JUnit reports and the game test reports (always, also on failure).
   - Upload the 2 jars as the workflow artifact `jars` with a retention of 7 days.
   - Upload the resource pack zip as its own workflow artifact `wolfarmor-resourcepack`, with a retention of 7 days. The
     artifact holds the file `build/packs/wolfarmor-resourcepack-<version>.zip` and nothing else. A tester can download
     the pack without the jars.
2. `datagen-clean`
   - `./gradlew :fabric:runDatagen`, then `git diff --exit-code -- common/src/generated`. A change in the output fails
     the job. This keeps the committed data equal to the providers.
3. `client-gametest` (see below)
4. `verify-jars`
   - Start the Fabric jar and the NeoForge jar as a dedicated server in a script. Wait for the `Done` line, send `stop`,
     and check the exit code. This detects a metadata error that the game tests may miss.

### 3. The client game test job

- `runs-on: ubuntu-24.04`. Install `xvfb` and `mesa-vulkan-drivers`. Java 25.
- Run `./gradlew :fabric:runProductionClientGameTest`. The task type is the Loom production run task with the virtual
  display, as the Fabric documentation shows. The JVM argument `-Dfabric.client.gametest.disableNetworkSynchronizer=true`
  is set for the known runner issue.
- Upload `build/run/clientGameTest/screenshots` always, also on failure. Keep for 7 days.
- The job has a timeout of 30 minutes.
- The job is a separate check. A failure marks the run red. If the job is flaky at first, set `continue-on-error` and
  remove it when the job is stable. This is a decision for the first month.

### 4. `release.yml`: on a version tag

Triggers: `push` of tags that match `v[0-9]*`. Permissions: `contents: write` for the release job only.

Steps:

1. `validate`
   - Check the tag with the pattern of the version rule.
   - Check that the tagged commit is on `main` (`git merge-base --is-ancestor`).
   - Read the tag object through the GitHub API. Fail if it is not an annotated tag, or if `verification.verified` is
     false. This enforces the signing rule.
2. `test`: calls `build.yml` as a reusable workflow (`workflow_call`) with the same commit. The release does not
   continue if any job fails.
3. `release` (needs `validate` and `test`)
   - Build with `-Pversion=<tag without v>`. Download the artifact of the test run or rebuild. Proposal: rebuild, so
     the jar names carry the release version.
   - Make the release notes from the commits since the last tag, with the generated notes of GitHub. The notes start
     with the list of the loaders and the Minecraft version.
   - `gh release create <tag> --verify-tag --generate-notes --title <tag>` with the 3 files. The resource pack zip is a
     release attachment, next to the 2 jars. The file name is the same as in the artifact.
   - Upload the resource pack zip also as the workflow artifact `wolfarmor-resourcepack` of the release run, with a
     retention of 90 days, so the file stays if a person deletes the release. A tag with a major version
     of 0 is marked as a pre-release.
   - Write a checksum file `SHA256SUMS` and attach it.
4. The release job does not push, does not edit the tag, and does not publish to another site.

### 5. Hardening

- Each action is pinned to a full commit SHA, with the version in a comment. A Dependabot file for the `github-actions`
  ecosystem updates the pins.
- The default `permissions` of each workflow is `contents: read`. Only `release` raises it.
- The workflows do not use `pull_request_target`. They use no secret other than the automatic `GITHUB_TOKEN`.
- The workflow does not run the Gradle wrapper of a pull request with write access. A step checks the wrapper jar with
  `gradle/actions/wrapper-validation`.
- Branch protection (a person sets it in the repository settings): require `build`, `datagen-clean` and `verify-jars` on
  `main`. This spec cannot set it.

### 6. Local use

- `./gradlew build` is the same call as the `build` job.
- `./gradlew :fabric:runClientGameTest` runs the client tests with a window on a developer computer.
- A script `scripts/release-check.ps1` (optional) prints what the release job would check for a tag: pattern, branch,
  signature (`git tag -v`).

## Approaches

| Approach   | Description                                                                    | Trade-off                                                                                       |
|------------|--------------------------------------------------------------------------------|-------------------------------------------------------------------------------------------------|
| A (picked) | 2 workflow files, `build.yml` reusable, and the release rebuilds from the tag. | The release always has a green test run on the same commit. One more build in the release.      |
| B          | One file with all jobs and conditions on `github.ref`.                         | One file to read. The conditions are hard to follow and the write permission is wider. Refused. |
| C          | The release uses the artifact of the `build` run.                              | No second build. The jar names carry the version of a non-release build. Refused.               |
| D          | Release with a tool such as release-please that edits the version in a commit. | It adds commits and a changelog file. The user wants tags to make the version. Refused.         |

## Risks

- The client game test may fail on a runner. The causes are the GPU, the display and the network synchronizer. The
  documented flag helps. The builder must run the job 10 times before it becomes a required check.
- The pattern lets `v1` and `v1.0.0` both exist. They give the same padded version `1.0.0`. The validate step must
  fail if a release with the padded version already exists.
- GitHub marks a tag as verified only if the tagger key is on the account of the tagger. A key on another device or
  another e-mail fails. The user must test it with a draft tag first.
- The NeoForge and Loom builds use the Gradle cache. A cache from a pull request must not feed the release. The
  `setup-gradle` action only writes the cache on the default branch, which handles this.
- The size of the artifacts. The jars and the zip are small. The screenshots may be large. Retention is 7 days.

## Tests

- A pull request that breaks a JUnit test, a Fabric game test and a NeoForge game test fails `build`. Check each with a
  draft branch.
- A pull request that changes a provider without running datagen fails `datagen-clean`.
- The `build` run has an artifact `wolfarmor-resourcepack` with 1 zip file. The zip has `pack.mcmeta` and the `assets`
  folder.
- The release has 3 attachments (2 jars and the zip), and the run has the artifact of the pack. The attachment and the
  artifact have the same SHA-256 hash.
- Tags: `v1`, `v1.2`, `v1.2.3` pass the pattern. `v1.2.3.4`, `1.2.3`, `v1.x` and `v-1` fail.
- A release in a fork or a test repository, with a tag on `main`, makes the release with 4 files and the right versions
  (`1.0.0` for `v1`). A tag on a branch that is not `main` fails. An unsigned tag fails.
- The jar metadata of the release has the padded version in `fabric.mod.json` and `neoforge.mods.toml`.

## Open questions

- Publish to Modrinth and CurseForge too? Not asked. It needs tokens and a project page. A later spec.
- Should `v0.x` be a pre-release? Proposal: yes.
- Should the release job also attach the datagen cache or the sources jar? Proposal: attach the sources jars of both
  loaders, because the build already makes them.
- Should the client test job run on each pull request or only on `main` and on tags? Proposal: each pull request, with
  the path filter `common/**`, `fabric/**` and the build files, so a docs change skips it.
