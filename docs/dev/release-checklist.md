# Release checklist

What must be true before a release candidate is considered qualified (Alpha 0.1 first). The implementer owns sequencing, tagging, draft creation and publication; there is no routine owner-approval gate. Missing credentials, provider access or physical hardware are execution constraints: prepare everything else, record the exact gap, and never claim an unperformed verification.

A failed item is a release blocker until fixed or explicitly classified as an external capability limit. It does not stop independent development.

## 1. Repository and source state

- [ ] main is the intended release source; inspect its exact HEAD, working tree, tags, releases, open PRs and issues. Do not merge a Dependabot PR without checking compatibility with the pinned toolchain.
- [ ] ci-data, ci-desktop (Windows MSVC and Linux GCC) and ci-android are green on the exact release-source SHA.
- [ ] The generators and checks pass on the release source: validate_data.py, pytest, gen_conformance.py --check, make_facts.py --check, make_parity.py --check, licenses.py --check and make_save_fixtures.py --check.
- [ ] docs/design/balance.md has no fight that is too hard or too slow. Fights stay easy on purpose.
- [ ] docs/design/translations.md has no untranslated text or glossary drift.
- [ ] [Unreleased] in CHANGELOG.md is reviewed and moved to the release version with its date.
- [ ] The version agrees in project.json, data/base/pack.json and desktop/vcpkg.json; Android versionCode is greater than the previous release.

## 2. Build, package and provenance

- [ ] Run the manual dry-run: gh workflow run release.yml. It must build from main, run data validation and both client workflows, and produce the release-files artifact without creating a public release.
- [ ] Download release-files and inspect the Windows ZIP, Linux TAR.GZ, Android debug APK, SPDX SBOM and SHA256SUMS.
- [ ] Run sha256sum -c SHA256SUMS in the extracted artifact directory; every file must pass.
- [ ] Verify that each package contains the applicable licenses, third-party notices and credits.
- [ ] Confirm the APK is labelled as a debug build until release signing is configured. Do not describe a debug APK as a signed production package.
- [ ] The latest nightly workflow is green on the release source or on a documented equivalent descendant: emulator API 30 and 34 lifecycle checks plus desktop streaming ThreadSanitizer.

## 3. Platform and gameplay qualification

- [ ] Windows and Linux builds start, render the opening scene, accept input, save and resume.
- [ ] Android starts, renders in portrait and landscape, accepts touch/controller input, and survives background/resume. Record whether a real GL context loss was deliberately induced; backgrounding alone does not prove that the context was lost.
- [ ] A save exported on one platform imports and continues on another; a save from the previous release still migrates correctly.
- [ ] Language switching, accessibility settings, HUD safe areas and all three graphics-quality profiles are checked on supported display configurations.
- [ ] Record physical-device Android FPS and frame-time diagnostics separately for Fenwick, a generated village and a dense combat scene, including the selected quality profile. Aggregate device traces must not be presented as scene-specific results. Track the work in [issue #305](https://github.com/progliodario/aethermoor/issues/305).
- [ ] Keep music and regional ambience disabled by default unless a separately validated replacement palette has been deliberately qualified.

When a physical device or desktop GUI is unavailable to the execution environment, mark only the corresponding hardware qualification incomplete. Continue all CI, emulator, code, documentation and packaging work; do not substitute CI metrics for hardware evidence.

## 4. Tag and publication

- [ ] All technical, content, licensing and packaging gates above are satisfied or their external execution limits are explicitly recorded.
- [ ] Push the tag v<version> matching project.json; the release workflow rebuilds all packages from that tag and creates a draft with the packages, SBOM and checksums.
- [ ] Inspect the draft and publish it when the release candidate is qualified. If signing credentials are not available, keep unsigned/debug packages clearly identified and do not claim a signed release.
- [ ] Update the canonical status document, roadmap, changelog, issue and milestone after publication.

## After release

- [ ] Record the released version and date in the roadmap and status document.
- [ ] Close the release milestone and update the next milestone's priorities.