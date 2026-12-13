#!/usr/bin/env bash
# Run the JUnit suite with Java 17 regardless of the system default JDK.
set -euo pipefail
export JAVA_HOME="$(/usr/libexec/java_home -v 17 2>/dev/null || echo "${JAVA_HOME:-}")"
exec mvn test
