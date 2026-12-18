#!/bin/bash
# Compiles the Java code and starts the Life Link server.
cd "$(dirname "$0")" || exit 1

if ! ls lib/*.jar >/dev/null 2>&1; then
  echo "Missing MySQL connector jar: put mysql-connector-j-8.4.0.jar inside the lib folder."
  exit 1
fi

mkdir -p out
javac -cp "lib/*" -d out src/lifelink/*.java || exit 1
java -cp "out:lib/*" lifelink.Main
