---
name: ios-archive
description: >
  Archives the iOS app for a manual App Store release: picks the next build number from
  Xcode Cloud, runs tools/ios-archive.sh, and leaves the archive open in Xcode's Organizer.
  Never uploads. Invoke with /ios-archive, optionally with a build number to override
  (e.g. /ios-archive 250).
disable-model-invocation: true
argument-hint: "[build-number]"
---

# iOS archive for a manual release

Use this when Xcode Cloud can't ship a release (for example during the known
`ci_post_clone.sh` outage) and the user will upload from Xcode instead.

This skill only adds the build-number lookup. The archiving itself is
`tools/ios-archive.sh`; read its header for what it checks.

## Never upload

Don't run `xcodebuild -exportArchive`, `altool`, `notarytool` or anything else that sends the
build to Apple. The user clicks **Distribute App** in the Organizer themselves. That's the
point of this skill: no upload permissions.

## Steps

1. **Check the checkout.** Run `git status --short`, `git describe --tags --exact-match` and
   `git rev-parse --short HEAD` from the repo root. The tree must be clean (the script refuses
   otherwise). For a release, HEAD should be the version tag, e.g. `0.2.0`. If it isn't,
   tell the user what HEAD is and ask before going on.

2. **Pick the build number.**
   - If the user passed one, use it.
   - Otherwise call `mcp__xcode-cloud__list_builds` with `limit: 1`. The newest run's `#N` is
     Xcode Cloud's latest build number, whatever its status (canceled and failed runs use up
     numbers too). Use `N + 1`.
   - Say which number you picked and why, in one line. If the user mentions an earlier manual
     upload with a higher number, use that number + 1 instead.

3. **Archive.** Run `tools/ios-archive.sh <build-number>` from the repo root with Bash
   `run_in_background: true`, since it takes several minutes. Don't start another iOS build
   meanwhile, and tell the user not to press Archive in Xcode until it finishes: both use the
   same DerivedData.

4. **Report.** When the script finishes:
   - On success it prints the version, build number and archive path, and it has already
     opened the Organizer. Pass along its "Next, by hand" steps: Distribute App >
     App Store Connect, then set Xcode Cloud's next build number to `build + 1`.
   - On failure, show the error lines it printed. The full log is at
     `build/ios-archive/archive-<version>-<build>.log`. Don't retry with a different number or
     different flags without asking.
