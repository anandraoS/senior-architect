#!/usr/bin/env bash
# tls-setup.sh - creates the local self-signed TLS material for the optional TLS connector (start.sh --tls, port 20403).
#
# Usage (from week-04):  bash scripts/tls-setup.sh [--force]
# Creates .run/tls/ (mode 700) containing
#   keystore.p12                PKCS12 keystore, alias parcelpath, RSA 2048, CN=localhost, SAN DNS:localhost and IP:127.0.0.1, valid 30 days
#   keystore.pass               random 32-character password (mode 600, NEVER printed, never on a command line: keytool reads it with
#                               -storepass:file and -keypass:file; the JVM gets it later as PB_TLS_KEYSTORE_PASSWORD)
#   parcelpath-localhost.pem    the certificate in PEM form: the trust anchor for 'curl --cacert' and for the lab tools '--cacert'
# It refuses to overwrite an existing keystore unless --force (which replaces keystore, password and certificate together). It prints
# the SHA-256 fingerprint line of the new certificate: compare it with 'openssl x509 -in .run/tls/parcelpath-localhost.pem -noout
# -fingerprint -sha256' if you want to be sure the file you trust is the one that was created.
# The certificate is self-signed and is trusted only where you pass the PEM explicitly (known defect 6); it expires after 30 days.
# UNVERIFIED (check C-06): keytool options -storepass:file, -keypass:file, -ext SAN=... and -exportcert -rfc on the macOS JDK 21; if keytool
# rejects an option, the symptom is its usage text and this script removes the partial files and exits 1.
# Exit status: 0 created; 1 refused (keystore exists) or keytool failed.
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

FORCE="false"
while [ $# -gt 0 ]; do
  case "$1" in
    --force) FORCE="true"; shift ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done

need_cmd keytool
TLS_DIR="$RUN_DIR/tls"
KEYSTORE="$TLS_DIR/keystore.p12"
PASSFILE="$TLS_DIR/keystore.pass"
PEM="$TLS_DIR/parcelpath-localhost.pem"

if [ -e "$KEYSTORE" ] && [ "$FORCE" != "true" ]; then
  log "a keystore already exists: ${KEYSTORE#"$PROJECT_DIR"/}. Nothing was changed. Use --force to replace it (new password, new certificate)."
  exit 1
fi
if [ -L "$TLS_DIR" ] || [ -L "$RUN_DIR" ]; then
  die "$RUN_DIR or $TLS_DIR is a symbolic link; refusing to write key material there"
fi

mkdir -p "$TLS_DIR"
chmod 700 "$RUN_DIR" "$TLS_DIR"
rm -f "$KEYSTORE" "$PASSFILE" "$PEM"

# 32 random characters (hex) from /dev/urandom; written with the umask 077 and then chmod 600; never echoed.
od -An -N24 -tx1 /dev/urandom | tr -d ' \n' | cut -c1-32 > "$PASSFILE"
chmod 600 "$PASSFILE"
[ "$(wc -c < "$PASSFILE" | tr -d ' ')" -ge 32 ] || { rm -f "$PASSFILE"; die "could not generate the keystore password"; }

cleanup_partial() { rm -f "$KEYSTORE" "$PASSFILE" "$PEM"; }

log "generating the key pair and the self-signed certificate (valid 30 days)"
if ! keytool -genkeypair -alias parcelpath -keyalg RSA -keysize 2048 -validity 30 \
    -dname "CN=localhost" -ext "SAN=dns:localhost,ip:127.0.0.1" \
    -storetype PKCS12 -keystore "$KEYSTORE" -storepass:file "$PASSFILE" -keypass:file "$PASSFILE" >/dev/null; then
  cleanup_partial
  die "keytool -genkeypair failed (UNVERIFIED options, check C-06); partial files removed"
fi
chmod 600 "$KEYSTORE"

log "exporting the certificate as PEM"
if ! keytool -exportcert -rfc -alias parcelpath -storetype PKCS12 -keystore "$KEYSTORE" -storepass:file "$PASSFILE" -file "$PEM" >/dev/null; then
  cleanup_partial
  die "keytool -exportcert failed (UNVERIFIED options, check C-06); partial files removed"
fi
chmod 600 "$PEM"

FINGERPRINT="$(keytool -list -alias parcelpath -storetype PKCS12 -keystore "$KEYSTORE" -storepass:file "$PASSFILE" 2>/dev/null | grep -E 'SHA-?256' | sed -n '1p' || true)"
echo "created ${KEYSTORE#"$PROJECT_DIR"/}  (password in ${PASSFILE#"$PROJECT_DIR"/}, mode 600, not printed)"
echo "created ${PEM#"$PROJECT_DIR"/}  (trust anchor for curl --cacert and lab tools --cacert)"
if [ -n "$FINGERPRINT" ]; then
  echo "$FINGERPRINT"
else
  echo "fingerprint line not found in 'keytool -list' output; compare with: openssl x509 -in .run/tls/parcelpath-localhost.pem -noout -fingerprint -sha256"
fi
echo "next: bash scripts/start.sh --tls --lab"
