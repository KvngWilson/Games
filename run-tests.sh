#!/bin/bash

# Test runner script for all games

JUNIT_JAR="junit-platform-console-standalone-1.10.1.jar"
JUNIT_URL="https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.1/junit-platform-console-standalone-1.10.1.jar"

# Download JUnit if not present
if [ ! -f "$JUNIT_JAR" ]; then
    echo "Downloading JUnit Platform Console Standalone..."
    wget -q "$JUNIT_URL" -O "$JUNIT_JAR"
    if [ $? -ne 0 ]; then
        echo "Failed to download JUnit. Please download manually from:"
        echo "$JUNIT_URL"
        exit 1
    fi
    echo "JUnit downloaded successfully."
fi

echo "================================"
echo "Running Chess Tests"
echo "================================"
cd Chess
javac -cp "../$JUNIT_JAR:." Chess/*.java Chess/pieces/*.java test/*.java 2>&1
if [ $? -eq 0 ]; then
    java -jar "../$JUNIT_JAR" --class-path ".:test" --scan-class-path --include-classname ".*Test"
else
    echo "Chess compilation failed"
fi
cd ..

echo ""
echo "================================"
echo "Running Shogi Tests"
echo "================================"
cd Shogi
javac -cp "../$JUNIT_JAR:." Shogi/*.java Shogi/pieces/*.java test/*.java 2>&1
if [ $? -eq 0 ]; then
    java -jar "../$JUNIT_JAR" --class-path ".:test" --scan-class-path --include-classname ".*Test"
else
    echo "Shogi compilation failed"
fi
cd ..

echo ""
echo "================================"
echo "Running Go Tests"
echo "================================"
cd Go
javac -cp "../$JUNIT_JAR:." Go/*.java test/*.java 2>&1
if [ $? -eq 0 ]; then
    java -jar "../$JUNIT_JAR" --class-path ".:test" --scan-class-path --include-classname ".*Test"
else
    echo "Go compilation failed"
fi
cd ..

echo ""
echo "================================"
echo "All Tests Complete"
echo "================================"
