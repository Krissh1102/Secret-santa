
set -euo pipefail
cd "$(dirname "$0")"
JUNIT=${JUNIT:-/usr/share/java/junit-platform-console-standalone.jar}
OUT=$(mktemp -d); trap 'rm -rf "$OUT"' EXIT
javac -Xlint:all -d "$OUT" -cp "$JUNIT" \
  $(find src/main/java/com/secretsanta/{matching,repository/Store.java,service,exception} src/test/java/com/secretsanta/{matching,service,support} -name '*.java')
java -jar "$JUNIT" execute -cp "$OUT" --scan-classpath --details=tree --disable-banner
