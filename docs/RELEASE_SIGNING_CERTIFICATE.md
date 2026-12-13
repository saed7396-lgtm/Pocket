# Release signing certificate continuity

The published v0.4.2 and v0.4.3 APKs were downloaded from their GitHub Releases. Their APK v2 signer certificate DER entries were independently extracted and SHA-256 hashed.

- v0.4.2 signer certificate SHA-256: `8A10810EE57E065FF6D82B70665F5B1AA171FB3F023F3C25888D899D90A8A649`
- v0.4.3 signer certificate SHA-256: `8A10810EE57E065FF6D82B70665F5B1AA171FB3F023F3C25888D899D90A8A649`
- Result: **identical signing certificate fingerprints**.

Android validation and the signed release workflow pin this fingerprint and fail if a signed APK is produced with a different certificate. An unsigned validation artifact is allowed only when release-signing secrets are not configured; the signed release workflow always requires all four signing secrets and a matching certificate.

This fingerprint identifies the signing certificate, not the private keystore. Never commit the keystore, passwords, or private key.
