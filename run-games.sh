#!/bin/bash

set -e

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"

show_menu() {
  echo "================================"
  echo " Games Launcher"
  echo "================================"
  echo "1) Chess - Console"
  echo "2) Chess - GUI"
  echo "3) Shogi - Console"
  echo "4) Shogi - GUI"
  echo "5) Go - Console"
  echo "6) Go - GUI"
  echo "7) Run All GUIs"
  echo "8) Exit"
  echo "================================"
}

run_chess_console() {
  cd "$ROOT_DIR/Chess"
  javac Chess/*.java Chess/pieces/*.java
  java Chess.ChessGame
}

run_chess_gui() {
  cd "$ROOT_DIR/Chess"
  javac Chess/*.java Chess/pieces/*.java
  java Chess.ChessGUI &
}

run_shogi_console() {
  cd "$ROOT_DIR/Shogi"
  javac Shogi/*.java Shogi/pieces/*.java
  java Shogi.ShogiGame
}

run_shogi_gui() {
  cd "$ROOT_DIR/Shogi"
  javac Shogi/*.java Shogi/pieces/*.java
  java Shogi.ShogiGUI &
}

run_go_console() {
  cd "$ROOT_DIR/Go"
  javac Go/*.java
  java Go.GoGame
}

run_go_gui() {
  cd "$ROOT_DIR/Go"
  javac Go/*.java
  java Go.GoGUI &
}

run_all_guis() {
  run_chess_gui
  run_shogi_gui
  run_go_gui
}

while true; do
  show_menu
  read -r -p "Select an option: " choice
  case "$choice" in
    1) run_chess_console ;;
    2) run_chess_gui ;;
    3) run_shogi_console ;;
    4) run_shogi_gui ;;
    5) run_go_console ;;
    6) run_go_gui ;;
    7) run_all_guis ;;
    8) exit 0 ;;
    *) echo "Invalid option. Please try again." ;;
  esac
  echo ""
 done
