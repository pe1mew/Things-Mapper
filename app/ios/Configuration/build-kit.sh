#!/bin/bash
# SPDX-License-Identifier: GPL-3.0-only
# Additional permission: see license.md (GPLv3 section 7)
#
# Build phase of the app targets: builds the framework ThingsMapperKit for the
# edition, platform and configuration that Xcode is building, and draws the icon.
set -euo pipefail

# Xcode started from the Dock knows no JAVA_HOME; CI sets it itself
if java_home=$(/usr/libexec/java_home -F -v 21 2>/dev/null); then
    export JAVA_HOME=$java_home
elif [ -z "${JAVA_HOME:-}" ]; then
    echo "error: JDK 21 not found; see app/ios/README.md" >&2
    exit 1
fi

"$SRCROOT/../../gradlew" -p "$SRCROOT/.." --console=plain \
    -Pthingsmapper.edition="$THINGSMAPPER_EDITION" \
    :ios-kit:embedAndSignAppleFrameworkForXcode :desktop:drawIosIcon
