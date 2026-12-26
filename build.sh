#!/usr/bin/env bash
set -e
mvn clean package
echo "SUCCESS! Your plugin JAR is ready at: target/SpinCraft-2.1.2.jar"
