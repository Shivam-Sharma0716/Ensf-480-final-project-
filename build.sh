#!/bin/sh
# Builds the submission: a runnable JAR (with the SQLite driver and schema inside) and a source zip.
# Run from the project root on macOS or Linux:   sh build.sh
# Requires JDK 17 or newer (javac and jar on the PATH).
set -e
ROOT="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT"
BUILD=build/jar
OUT=submission
rm -rf build "$OUT"
mkdir -p "$BUILD" "$OUT"

echo "Compiling (Java 17 target)..."
javac --release 17 -encoding UTF-8 -cp "lib/*" -d "$BUILD" $(find src -name "*.java")

echo "Bundling the SQLite driver and schema..."
cp database/schema.sql "$BUILD/schema.sql"
( cd "$BUILD" && for dep in "$ROOT"/lib/*.jar; do jar xf "$dep"; done )
rm -f "$BUILD"/META-INF/*.SF "$BUILD"/META-INF/*.RSA "$BUILD"/META-INF/*.DSA "$BUILD"/META-INF/MANIFEST.MF

echo "Creating FlightReservationSystem.jar..."
jar --create --file "$OUT/FlightReservationSystem.jar" --main-class flightres.Main -C "$BUILD" .

echo "Creating source zip..."
( cd "$ROOT" && zip -qr "$OUT/FlightReservationSystem_Source.zip" src database/schema.sql README.md build.sh )

echo "Creating the single submission zip (JAR + source zip)..."
( cd "$OUT" && zip -q Group11_FlightReservationSystem_Submission.zip FlightReservationSystem.jar FlightReservationSystem_Source.zip )

echo "Done. Run with:  java -jar $OUT/FlightReservationSystem.jar"
