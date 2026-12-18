#!/usr/bin/env bash
# 署名鍵を新規作成する。生成した .jks とパスワードは必ず自分で安全に保管すること（紛失するとアプリを更新できない）。
set -eu
out=${1:-genba-release.jks}
read -rsp "鍵のパスワード（6文字以上）: " pw; echo
keytool -genkeypair -v -keystore "$out" -alias genba -keyalg RSA -keysize 2048 -validity 10000 -storepass "$pw" -keypass "$pw" -dname "CN=Genba Picklist"
echo "作成: $out （base64化: base64 -w0 $out ）"
