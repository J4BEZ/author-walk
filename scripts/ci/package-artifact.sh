#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$PROJECT_ROOT"

# bootJar only: the plain JAR cannot start Spring Boot by itself.
shopt -s nullglob
jars=()
for jar in backend/build/libs/*.jar; do
    [[ "$jar" == *-plain.jar ]] || jars+=("$jar")
done
if [[ ${#jars[@]} -ne 1 ]]; then
    printf 'Expected one executable JAR, found %s.\n' "${#jars[@]}" >&2
    exit 1
fi
test -f frontend/dist/index.html

# A fresh CodeBuild checkout has no root dist folder. Refuse stale output.
if [[ -e dist ]]; then
    printf 'dist already exists; use a fresh checkout or move old output.\n' >&2
    exit 1
fi
mkdir -p dist/backend dist/frontend
cp -- "${jars[0]}" dist/backend/app.jar
cp -R frontend/dist/. dist/frontend/
printf 'Packaged backend/app.jar and frontend static files.\n'
