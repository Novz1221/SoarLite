#!/usr/bin/env bash
set -euo pipefail
dir=$(mktemp -d)
trap 'rm -rf "$dir"' EXIT
base=https://repo.maven.apache.org/maven2/org
for name in lwjgl lwjgl-stb lwjgl-glfw lwjgl-opengl; do
  for suffix in '' -natives-linux; do
    file="$name-3.4.3$suffix.jar"
    curl -fsSL --retry 3 "$base/lwjgl/$name/3.4.3/$file" -o "$dir/$file"
  done
done
curl -fsSL --retry 3 "$base/joml/joml/1.10.8/joml-1.10.8.jar" -o "$dir/joml.jar"
javac -cp "$dir/*" -d "$dir" src/main/java/com/soarclient/skia/gl/*.java src/main/java/com/soarclient/gui/settings/SettingsText.java ci/RenderCheck.java
javac -d "$dir" src/main/java/com/soarclient/gui/settings/SettingsLayout.java src/main/java/com/soarclient/gui/appearance/AppearanceConfig.java ci/SettingsCheck.java ci/AppearanceCheck.java
java -cp "$dir" SettingsCheck
java -cp "$dir" AppearanceCheck
LIBGL_ALWAYS_SOFTWARE=1 xvfb-run -a java --enable-native-access=ALL-UNNAMED -cp "$dir:$dir/*" RenderCheck
