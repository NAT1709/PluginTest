#!/usr/bin/env bash
set -e
mvn clean package
echo "SUCCESS! Your plugin JAR is ready at: target/CS2Crate-2.1.0.jar"
