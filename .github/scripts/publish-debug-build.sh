#!/usr/bin/env bash
# Publishes a debug APK as the prerelease that the debug app's in-app updater reads (tag `debug-<channel>`),
# replacing the previous build of the same channel. Usage:
#   publish-debug-build.sh <channel> <title> <target-sha> <apk>
# Needs GH_TOKEN with contents: write and GITHUB_REPOSITORY.
set -euo pipefail

channel="$1"
title="$2"
target_sha="$3"
apk="$4"
tag="debug-${channel}"

if gh release view "$tag" --repo "$GITHUB_REPOSITORY" > /dev/null 2>&1; then
  gh release delete "$tag" --repo "$GITHUB_REPOSITORY" --cleanup-tag --yes
fi

gh release create "$tag" "$apk" \
  --repo "$GITHUB_REPOSITORY" \
  --prerelease \
  --latest=false \
  --target "$target_sha" \
  --title "$title" \
  --notes "Debug build of ${channel} at ${target_sha}, for the in-app updater of debug builds. Not a release."
