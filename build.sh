#!/bin/bash
# 一键编译脚本
set -e
cd "$(dirname "$0")"

if [ ! -d "gradle" ]; then
    echo "[*] gradle wrapper 不存在，使用本地 gradle"
    gradle assembleRelease
else
    ./gradlew assembleRelease
fi

echo "[√] APK 输出路径:"
find app/build/outputs/apk -name "*.apk" -exec ls -lh {} \;
