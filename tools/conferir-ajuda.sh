#!/usr/bin/env bash
# Abre uma batalha no jar sob Xvfb e confere o F1 com o RoboAjuda.java.
set -u
JAR="${1:-motor/target/fronteiras-de-fogo.jar}"
xvfb-run -a -s "-screen 0 1600x900x24" bash -c "
  java -Djogo.direto=true -Djogo.idioma=pt -jar '$JAR' >/dev/null 2>&1 &
  JP=\$!
  java tools/RoboAjuda.java 8000
  R=\$?
  kill \$JP 2>/dev/null
  exit \$R"
