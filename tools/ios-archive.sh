#!/bin/bash
# Archives the iOS app for an App Store release and opens it in Xcode's Organizer.
#
# Builds the `iosApp` scheme in the Release configuration, which compiles the shared
# Kotlin framework with buildkonfig.flavor=production (see the "Compile Kotlin Framework"
# build phase). The build number is stamped in as CURRENT_PROJECT_VERSION, because the
# Release target leaves it empty and Xcode Cloud normally fills it in.
#
# The archive is saved in Xcode's own archives folder, so it appears in the Organizer
# like an archive made from Product > Archive. This script never uploads anything:
# Distribute App > App Store Connect stays a manual step in the Organizer.
#
# Usage:   tools/ios-archive.sh <build-number>
# Example: tools/ios-archive.sh 243
#
# Pick a build number Xcode Cloud hasn't used yet (its latest build number + 1), and
# afterwards set Xcode Cloud's next build number past it. The /ios-archive skill
# does both lookups for you.

set -euo pipefail

if [ $# -ne 1 ] || ! [[ "$1" =~ ^[1-9][0-9]*$ ]]; then
  echo "Usage: $0 <build-number>"
  echo "Example: $0 243"
  exit 1
fi

BUILD_NUMBER="$1"
REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd)"
PROJECT="$REPO_ROOT/iosApp/Kluvs.xcodeproj"
SCHEME="iosApp"
CONFIGURATION="Release"

cd "$REPO_ROOT"

# 1. Only archive committed code, so the build matches a known commit.
if [ -n "$(git status --porcelain)" ]; then
  echo "❌ The working tree has uncommitted changes. Commit or stash them first:"
  git status --short
  exit 1
fi

COMMIT="$(git rev-parse --short HEAD)"
TAG="$(git describe --tags --exact-match 2>/dev/null || true)"
BRANCH="$(git branch --show-current)"

# 2. Read the version the archive will carry.
MARKETING_VERSION="$(xcodebuild -project "$PROJECT" -scheme "$SCHEME" -configuration "$CONFIGURATION" \
  -showBuildSettings 2>/dev/null | awk -F' = ' '/^ *MARKETING_VERSION = /{print $2; exit}')"

if [ -z "$MARKETING_VERSION" ]; then
  echo "❌ Couldn't read MARKETING_VERSION from the $SCHEME scheme."
  exit 1
fi

echo "📦 Archiving Kluvs $MARKETING_VERSION ($BUILD_NUMBER)"
echo "   Commit:  $COMMIT${TAG:+ (tag $TAG)}${BRANCH:+ on $BRANCH}"
if [ -z "$TAG" ]; then
  echo "   ⚠️  HEAD isn't a release tag. Check out the tag (e.g. git checkout $MARKETING_VERSION) if this is a release."
elif [ "$TAG" != "$MARKETING_VERSION" ]; then
  echo "   ⚠️  Tag $TAG doesn't match MARKETING_VERSION $MARKETING_VERSION."
fi

# 3. Archive straight into Xcode's archives folder so the Organizer lists it.
ARCHIVES_DIR="$HOME/Library/Developer/Xcode/Archives/$(date +%Y-%m-%d)"
ARCHIVE_PATH="$ARCHIVES_DIR/Kluvs $MARKETING_VERSION ($BUILD_NUMBER) $(date +%H.%M.%S).xcarchive"
LOG_DIR="$REPO_ROOT/build/ios-archive"
LOG_FILE="$LOG_DIR/archive-$MARKETING_VERSION-$BUILD_NUMBER.log"
mkdir -p "$ARCHIVES_DIR" "$LOG_DIR"

echo "⏳ Running xcodebuild archive (several minutes). Log: $LOG_FILE"
if ! xcodebuild archive \
    -project "$PROJECT" \
    -scheme "$SCHEME" \
    -configuration "$CONFIGURATION" \
    -destination 'generic/platform=iOS' \
    -archivePath "$ARCHIVE_PATH" \
    -allowProvisioningUpdates \
    CURRENT_PROJECT_VERSION="$BUILD_NUMBER" > "$LOG_FILE" 2>&1; then
  echo "❌ Archive failed. Last lines of the log:"
  grep -E "error:|\*\* ARCHIVE" "$LOG_FILE" | tail -20 || tail -20 "$LOG_FILE"
  exit 1
fi

# 4. Check the archive is what we meant to build before handing it over.
INFO_PLIST="$ARCHIVE_PATH/Info.plist"
ARCHIVED_VERSION="$(/usr/libexec/PlistBuddy -c 'Print :ApplicationProperties:CFBundleShortVersionString' "$INFO_PLIST")"
ARCHIVED_BUILD="$(/usr/libexec/PlistBuddy -c 'Print :ApplicationProperties:CFBundleVersion' "$INFO_PLIST")"

if [ "$ARCHIVED_VERSION" != "$MARKETING_VERSION" ] || [ "$ARCHIVED_BUILD" != "$BUILD_NUMBER" ]; then
  echo "❌ The archive says $ARCHIVED_VERSION ($ARCHIVED_BUILD), expected $MARKETING_VERSION ($BUILD_NUMBER)."
  echo "   Archive: $ARCHIVE_PATH"
  exit 1
fi

if ! grep -q "buildkonfig.flavor=production" "$LOG_FILE"; then
  echo "❌ The shared framework wasn't built with the production flavor. Don't upload this archive."
  echo "   Archive: $ARCHIVE_PATH"
  exit 1
fi

echo "✅ Archived Kluvs $ARCHIVED_VERSION ($ARCHIVED_BUILD), production flavor."
echo "   $ARCHIVE_PATH"

# 5. Opening the archive brings up the Organizer with it selected.
open "$ARCHIVE_PATH"

echo ""
echo "Next, by hand:"
echo "  1. In the Organizer: Distribute App > App Store Connect > Upload."
echo "  2. In App Store Connect > Xcode Cloud > Settings > Build Number,"
echo "     set the next build number to $((BUILD_NUMBER + 1)) so Xcode Cloud doesn't reuse $BUILD_NUMBER."
