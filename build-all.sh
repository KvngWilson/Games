#!/bin/bash
# Build script for Games workspace with common package

set -e  # Exit on error

echo "================================"
echo "Building Games Workspace"
echo "================================"
echo

# Colors for output
GREEN='\033[0;32m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Create bin directory if it doesn't exist
mkdir -p bin

# Build common package first
echo -e "${BLUE}[1/4] Building common package...${NC}"
javac -d bin common/*.java common/chess/*.java common/shogi/*.java common/go/*.java 2>&1
if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ Common package compiled successfully${NC}"
else
    echo "✗ Failed to compile common package"
    exit 1
fi
echo

# Build Chess
echo -e "${BLUE}[2/4] Building Chess...${NC}"
cd Chess
javac -cp ../bin -d ../bin Chess/*.java Chess/pieces/*.java 2>&1
if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ Chess compiled successfully${NC}"
else
    echo "✗ Failed to compile Chess"
    cd ..
    exit 1
fi
cd ..
echo

# Build Shogi
echo -e "${BLUE}[3/4] Building Shogi...${NC}"
cd Shogi
javac -cp ../bin -d ../bin Shogi/*.java Shogi/pieces/*.java 2>&1
if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ Shogi compiled successfully${NC}"
else
    echo "✗ Failed to compile Shogi"
    cd ..
    exit 1
fi
cd ..
echo

# Build Go
echo -e "${BLUE}[4/4] Building Go...${NC}"
cd Go
javac -cp ../bin -d ../bin Go/*.java 2>&1
if [ $? -eq 0 ]; then
    echo -e "${GREEN}✓ Go compiled successfully${NC}"
else
    echo "✗ Failed to compile Go"
    cd ..
    exit 1
fi
cd ..
echo

echo "================================"
echo -e "${GREEN}Build completed successfully!${NC}"
echo "================================"
echo
echo "To run games:"
echo "  Chess:  java -cp bin Chess.ChessGUI"
echo "  Shogi:  java -cp bin Shogi.ShogiGUI"
echo "  Go:     java -cp bin Go.GoGUI"
echo
