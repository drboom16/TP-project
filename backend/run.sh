#!/usr/bin/env bash
# Run the backend with Java 17 regardless of the system default JDK.
set -euo pipefail
export JAVA_HOME="$(/usr/libexec/java_home -v 17 2>/dev/null || echo "${JAVA_HOME:-}")"
exec mvn spring-boot:run
