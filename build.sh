#!/usr/bin/env bash
set -e
echo "Building CS2Crate Plugin for Paper 26.2..."
mvn clean package
echo "SUCCESS! Your plugin JAR is ready at: target/CS2Crate-2.0.0.jar"
