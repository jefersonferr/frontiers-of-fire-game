#!/usr/bin/env bash
# EMPACOTAR — a versão para quem joga: o jogo com o Java dentro, sem pedir
# instalação de nada. Roda no sistema de destino (o jpackage não faz pacote
# cruzado): no Linux gera .tar.gz e .deb; no Windows (Git Bash), .zip e,
# se o WiX estiver no PATH, .msi.
#
#   tools/empacotar.sh 0.1.0
#
# Precisa do jar já montado (mvn package) e de um JDK 21 com jlink e
# jpackage. Saída em motor/target/pacote/.
set -euo pipefail

VERSAO="${1:-0.1.0}"
RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
JAR="$RAIZ/motor/target/fronteiras-de-fogo.jar"
PACOTE="$RAIZ/motor/pacote"
SAIDA="$RAIZ/motor/target/pacote"

[ -f "$JAR" ] || { echo "falta o jar: rode mvn package antes" >&2; exit 2; }
case "$(uname -s)" in
  Linux*) SO=linux ;;
  MINGW*|MSYS*|CYGWIN*) SO=windows ;;
  *) echo "sistema não suportado: $(uname -s)" >&2; exit 2 ;;
esac

rm -rf "$SAIDA"
mkdir -p "$SAIDA/entrada" "$SAIDA/conteudo"
cp "$JAR" "$SAIDA/entrada/"
cp "$PACOTE/AVISOS-DE-TERCEIROS.txt" "$SAIDA/conteudo/"
cp -r "$PACOTE/licencas" "$SAIDA/conteudo/"
[ -f "$RAIZ/LICENSE" ] && cp "$RAIZ/LICENSE" "$SAIDA/conteudo/"

# O JAVA MÍNIMO: só os módulos que o jogo usa (jdeps: java.base,
# java.desktop, jdk.unsupported). O runtime leva a própria pasta legal/.
jlink --add-modules java.base,java.desktop,jdk.unsupported \
      --strip-debug --no-header-files --no-man-pages --compress=zip-6 \
      --output "$SAIDA/runtime"

COMUM=(--app-version "$VERSAO"
       --vendor "Fronteiras de Fogo"
       --description "Fronteiras de Fogo - a batalha do Fortim Atalaia (Guarapuava, 1810)"
       --copyright "Fronteiras de Fogo"
       --input "$SAIDA/entrada"
       --main-jar fronteiras-de-fogo.jar
       --main-class fronteiras.motor.Desktop
       --runtime-image "$SAIDA/runtime"
       --app-content "$SAIDA/conteudo/AVISOS-DE-TERCEIROS.txt"
       --app-content "$SAIDA/conteudo/licencas"
       --dest "$SAIDA")
[ -f "$SAIDA/conteudo/LICENSE" ] && COMUM+=(--app-content "$SAIDA/conteudo/LICENSE")

if [ "$SO" = linux ]; then
  NOME=fronteiras-de-fogo
  jpackage --type app-image --name "$NOME" --icon "$PACOTE/icone-256.png" "${COMUM[@]}"
  tar -C "$SAIDA" -czf "$SAIDA/$NOME-$VERSAO-linux-x64.tar.gz" "$NOME"
  if command -v dpkg-deb >/dev/null; then
    jpackage --type deb --name "$NOME" --icon "$PACOTE/icone-256.png" \
             --linux-shortcut --linux-menu-group Game --linux-app-category games \
             --linux-package-name "$NOME" "${COMUM[@]}"
  fi
else
  NOME="Fronteiras de Fogo"
  jpackage --type app-image --name "$NOME" --icon "$PACOTE/fronteiras-de-fogo.ico" "${COMUM[@]}"
  (cd "$SAIDA" && powershell -NoProfile -Command \
     "Compress-Archive -Path '$NOME' -DestinationPath 'fronteiras-de-fogo-$VERSAO-windows-x64.zip'")
  if command -v candle.exe >/dev/null || command -v wix.exe >/dev/null; then
    jpackage --type msi --name "$NOME" --icon "$PACOTE/fronteiras-de-fogo.ico" \
             --win-menu --win-menu-group "Fronteiras de Fogo" --win-shortcut --win-dir-chooser \
             --win-upgrade-uuid 6b1d9c0e-3f4a-4c55-9a1e-1810a7a1a1a0 "${COMUM[@]}"
  else
    echo "WiX não encontrado: sem .msi (o .zip portátil foi gerado)"
  fi
fi

echo
echo "pacotes em $SAIDA:"
ls -la "$SAIDA" | grep -E '\.(tar\.gz|deb|zip|msi)$' || true
