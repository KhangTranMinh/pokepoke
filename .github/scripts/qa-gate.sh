#!/usr/bin/env bash
# Gate của Distribute · QA (docs/design/build.md §12.2): chỉ build khi merge PR bump version vào release/**.
# Env: GH_TOKEN, GITHUB_REPOSITORY, GITHUB_SHA, GITHUB_REF_NAME, GITHUB_EVENT_NAME;
# GITHUB_OUTPUT / GITHUB_STEP_SUMMARY (nếu không có thì in ra stdout).
set -euo pipefail

OUT="${GITHUB_OUTPUT:-/dev/stdout}"
SUMMARY="${GITHUB_STEP_SUMMARY:-/dev/stdout}"

decide() { # $1 = true|false, $2 = lý do
  echo "build=$1" >> "$OUT"
  echo "Gate qa: build=$1 — $2" >> "$SUMMARY"
  echo "Gate qa: build=$1 — $2"
}

if [ "${GITHUB_EVENT_NAME:-}" = "workflow_dispatch" ]; then
  decide true "chạy tay (workflow_dispatch)"
  exit 0
fi

repo="${GITHUB_REPOSITORY:?}"
sha="${GITHUB_SHA:?}"
branch="${GITHUB_REF_NAME:?}"

pr=$(gh api "repos/$repo/commits/$sha/pulls" \
  --jq "[.[] | select(.merge_commit_sha == \"$sha\")] | first // empty | {number, base: .base.ref, head: .head.ref} | \"\(.number) \(.base) \(.head)\"")

if [ -z "$pr" ]; then
  decide false "không có PR nào có merge commit $sha (vd. push tạo branch kèm commit sửa version)"
  exit 0
fi
read -r number base head <<< "$pr"

if [ "$base" != "$branch" ]; then
  decide false "PR #$number có base '$base' khác branch đang push '$branch'"
  exit 0
fi

files=$(gh api "repos/$repo/pulls/$number/files" --paginate --jq '.[].filename')

if [[ "$head" != bump/* ]]; then
  if printf '%s\n' "$files" | grep -qx 'version.properties'; then
    echo "::warning::PR #$number (head '$head') sửa version.properties nhưng không phải branch bump/*; version chỉ đổi qua PR bump (build.md §12.5)"
  fi
  decide false "PR #$number có head '$head' không bắt đầu bằng 'bump/'"
  exit 0
fi

extra=$(printf '%s\n' "$files" | grep -vx 'version.properties' || true)
if [ -n "$extra" ]; then
  echo "::error::PR bump #$number sửa thêm file ngoài version.properties:"
  printf '%s\n' "$extra" | sed 's/^/  - /'
  echo "build=false" >> "$OUT"
  {
    echo "Gate qa: build=false — PR bump #$number sửa thêm file ngoài version.properties:"
    printf '%s\n' "$extra" | sed 's/^/- /'
  } >> "$SUMMARY"
  exit 1
fi

decide true "PR bump #$number chỉ sửa version.properties"
