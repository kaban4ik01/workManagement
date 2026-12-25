#!/usr/bin/env bash
set -euo pipefail

cd -- "$(dirname -- "${BASH_SOURCE[0]}")"

mode="${1:-check}"
if [[ $# -gt 1 || ( "$mode" != check && "$mode" != format ) ]]; then
    echo "Использование: bash quality.sh [check|format]" >&2
    exit 2
fi

mkdir -p .tools

download() {
    local file=".tools/$1"
    local url="$2"
    local checksum="$3"
    if [[ ! -f "$file" ]]; then
        curl --fail --location --silent --show-error --retry 2 \
            --connect-timeout 15 --max-time 120 "$url" -o "$file.tmp"
        if ! echo "$checksum  $file.tmp" | sha256sum --check --status; then
            rm -f -- "$file.tmp"
            echo "Ошибка контрольной суммы: $1" >&2
            exit 1
        fi
        mv -- "$file.tmp" "$file"
    fi
    echo "$checksum  $file" | sha256sum --check --status
}

download checkstyle-10.21.4-all.jar \
    https://github.com/checkstyle/checkstyle/releases/download/checkstyle-10.21.4/checkstyle-10.21.4-all.jar \
    3c1d94d6ecc83e02dff587c9ba5b6b4ec4fec38c7a958eb587efec9b28e2f318
download google-java-format-1.25.2-all-deps.jar \
    https://github.com/google/google-java-format/releases/download/v1.25.2/google-java-format-1.25.2-all-deps.jar \
    25157797a0a972c2290b5bc71530c4f7ad646458025e3484412a6e5a9b8c9aa6

mapfile -d '' -t sources < <(find src -type f -name '*.java' -print0 | sort -z)
if [[ ${#sources[@]} -eq 0 ]]; then
    echo "Не найдены исходные файлы Java." >&2
    exit 1
fi

formatter=.tools/google-java-format-1.25.2-all-deps.jar
if [[ "$mode" == format ]]; then
    java -jar "$formatter" --aosp --replace "${sources[@]}"
else
    java -jar "$formatter" --aosp --dry-run --set-exit-if-changed "${sources[@]}"
fi

java -jar .tools/checkstyle-10.21.4-all.jar -c checkstyle.xml "${sources[@]}"
mkdir -p .tools/classes
javac --release 21 -encoding UTF-8 -Xlint:all,-classfile -Werror \
    -cp 'lib/*' -d .tools/classes "${sources[@]}"
echo "Форматирование, Checkstyle и предупреждения компилятора: успешно."
