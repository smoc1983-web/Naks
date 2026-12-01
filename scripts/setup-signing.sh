#!/usr/bin/env bash
# Run only locally in a trusted, authenticated GitHub CLI session.
set +x
set -euo pipefail
umask 077
repo=smoc1983-web/Naks
die(){ printf '%s\n' "$*" >&2; exit 1; }
for cmd in gh keytool base64 tr; do command -v "$cmd" >/dev/null || die "Required: $cmd"; done
gh auth status --hostname github.com
mode=${1:-}
case "$mode" in
  --configured) [[ $# == 1 ]] || die "Usage: $0 --configured";;
  --new) [[ $# == 1 ]] || die "Usage: $0 --new";;
  --existing) [[ $# == 3 ]] || die "Usage: $0 --existing /path/to/keystore alias";;
  *) die "Use --configured, --existing /path/to/keystore alias, or --new (only if no permanent NAKS key has ever existed).";;
esac
names=$(gh secret list --repo "$repo" --json name --jq '.[].name')
required=(NAKS_KEYSTORE_B64 NAKS_STORE_PASSWORD NAKS_KEY_ALIAS NAKS_KEY_PASSWORD)
present=0
for name in "${required[@]}"; do if grep -Fxq "$name" <<< "$names"; then present=$((present+1)); fi; done
if [[ "$mode" == --configured ]]; then
  [[ "$present" == 4 ]] || die "Not all four signing secrets exist."
else
  [[ "$present" != 4 ]] || die "All four secrets exist; refusing to overwrite. Use --configured."
  if [[ "$mode" == --new ]]; then
    [[ "$present" == 0 ]] || die "Some signing secrets exist; recover the existing key instead."
    tags=$(gh release list --repo "$repo" --limit 1 --json tagName --jq '.[].tagName')
    [[ -z "$tags" ]] || die "A release already exists; recover its signing key."
    printf 'Confirm that no permanent NAKS key has ever been created. Type CREATE: '
    read -r confirm
    [[ "$confirm" == CREATE ]] || die "Cancelled."
    dir="$HOME/.naks-signing"
    mkdir -p "$dir"
    chmod 700 "$dir"
    store="$dir/naks-release.p12"
    alias=naks
    [[ ! -e "$store" ]] || die "Existing key found at $store; use --existing."
  else
    store=$2; alias=$3
    [[ -f "$store" ]] || die "Keystore not found."
    printf 'Confirm this is the original permanent NAKS key. Type USE: '
    read -r confirm
    [[ "$confirm" == USE ]] || die "Cancelled."
  fi
  printf 'Keystore password: ' >&2; read -rs storepass; printf '\n' >&2
  [[ ${#storepass} -ge 6 ]] || die "Password must contain at least 6 characters."
  if [[ "$mode" == --new ]]; then
    printf 'Repeat password: ' >&2; read -rs again; printf '\n' >&2
    [[ "$storepass" == "$again" ]] || die "Passwords differ."
    unset again
    keypass=$storepass
    NAKS_LOCAL_PASS="$storepass" keytool -genkeypair -storetype PKCS12 -keystore "$store" -alias "$alias" -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=NAKS Android Release" -storepass:env NAKS_LOCAL_PASS -keypass:env NAKS_LOCAL_PASS
    chmod 600 "$store"
  else
    printf 'Private key password: ' >&2; read -rs keypass; printf '\n' >&2
    [[ -n "$keypass" ]] || die "Empty key password."
  fi
  NAKS_LOCAL_PASS="$storepass" keytool -list -v -keystore "$store" -alias "$alias" -storepass:env NAKS_LOCAL_PASS
  printf 'Keep an encrypted backup of %s and its passwords. Type UPLOAD to set the four repository secrets: ' "$store"
  read -r confirm
  [[ "$confirm" == UPLOAD ]] || die "Cancelled; key not uploaded."
  base64 < "$store" | tr -d '\r\n' | gh secret set NAKS_KEYSTORE_B64 --repo "$repo"
  printf '%s' "$storepass" | gh secret set NAKS_STORE_PASSWORD --repo "$repo"
  printf '%s' "$alias" | gh secret set NAKS_KEY_ALIAS --repo "$repo"
  printf '%s' "$keypass" | gh secret set NAKS_KEY_PASSWORD --repo "$repo"
  unset storepass keypass
fi
printf 'Signing configuration submitted. Run the signed release workflow now? Type RELEASE: '
read -r confirm
[[ "$confirm" == RELEASE ]] || exit 0
gh workflow run android.yml --repo "$repo" --ref main -f publish=true
printf '%s\n' "Check the actual result: https://github.com/$repo/actions"
