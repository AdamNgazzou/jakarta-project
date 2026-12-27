#!/usr/bin/env sh
# Runs Maven inside Docker (JDK 21 + Maven 3.9) for machines without a local JDK.
# Usage: ./mvn-docker.sh clean package      (same arguments as mvn)
set -e
M2="${M2_CACHE:-$HOME/.cache/library-m2}"
mkdir -p "$M2"
exec docker run --rm \
  -u "$(id -u):$(id -g)" \
  -v "$(pwd)":/app -w /app \
  -v "$M2":/var/maven/.m2 \
  -e MAVEN_CONFIG=/var/maven/.m2 \
  -e MAVEN_OPTS="-Xmx768m" -m 2g \
  maven:3.9-eclipse-temurin-21 \
  mvn -B -Duser.home=/var/maven "$@"
