# Release notes v224 (0.224.0)

## en-GB / en-US
• A sync fix under the hood, in
the shared Boo(k) core (0.6.1):
deletion notices from Vault are
signed messages, and this app's
signature check rewrote them
before checking — so genuine
Vault deletions failed the check
and were silently dropped. The
check now reads each message
exactly as written and signed,
so Vault deletions verify, merge
and are forwarded as they should.
Nothing else changes; anything
actually tampered with is still
rejected.
• No new features, no new
permissions. Installs straight
over v223.
• Sideload-only build: Play
stays on v222 until this has
your verdict.
