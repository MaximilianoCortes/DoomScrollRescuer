#!/bin/bash

# Define la ruta al archivo build.gradle.kts
GRADLE_FILE="app/build.gradle.kts"

# Verifica si el archivo existe
if [ ! -f "$GRADLE_FILE" ]; then
    echo "Error: Archivo $GRADLE_FILE no encontrado."
    exit 1
fi

# Lee versionCode y versionName actuales (ajustado para la sintaxis de Kotlin " = ")
VERSION_CODE=$(grep 'versionCode =' "$GRADLE_FILE" | awk '{print $3}')
VERSION_NAME=$(grep 'versionName =' "$GRADLE_FILE" | awk '{print $3}' | tr -d '"')

# Divide versionName en mayor, menor y parche
IFS='.' read -r -a VERSION_PARTS <<< "$VERSION_NAME"

# Extrae los números de versión
MAJOR=${VERSION_PARTS[0]}
MINOR=${VERSION_PARTS[1]}
PATCH=${VERSION_PARTS[2]:-0} # Usa 0 si no hay parche (ej: "1.0")

# Lógica para incrementar la versión
# Si el parche llega a 9, se resetea a 0 y se incrementa el menor.
if [ "$PATCH" -eq 9 ]; then
    NEW_PATCH=0
    NEW_MINOR=$((MINOR + 1))
else
    NEW_PATCH=$((PATCH + 1))
    NEW_MINOR=$MINOR
fi

# Construye el nuevo versionName
NEW_VERSION_NAME="${MAJOR}.${NEW_MINOR}.${NEW_PATCH}"
NEW_VERSION_CODE=$((VERSION_CODE + 1))

# Actualiza el archivo build.gradle.kts con los nuevos valores (usando " = ")
sed -i "s/versionCode = $VERSION_CODE/versionCode = $NEW_VERSION_CODE/" "$GRADLE_FILE"
sed -i "s/versionName = \"$VERSION_NAME\"/versionName = \"$NEW_VERSION_NAME\"/" "$GRADLE_FILE"

echo "Versión actualizada ✅"
echo "  versionCode: $NEW_VERSION_CODE"
echo "  versionName: $NEW_VERSION_NAME"