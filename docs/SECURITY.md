# SECURITY

The SPA holds access JWTs in memory for ten minutes. Random refresh values rotate on consumption and expire after seven days. Password resets use 15-minute codes. BCrypt checks passwords. The server checks current account epoch and scope and filters private rows before returning history. A required custom header on auth, strict cookies and same-origin requests with no cross-origin allowance guard cookie writes. Development HTTP disables Secure. Logout removes the refresh digest referenced in the JWT ID. Protected API reads verify this binding and the account epoch. WebSockets authenticate on the first message and send only refresh signals until expiry, with no ticket text or identifiers. A socket may still receive an invalidation signal until expiry after logout.

Residual risks include shared synthetic credentials, account-only throttling with per-account locking, timing differences on unknown accounts, no antivirus, no immutable audit sink, limited field validation and a privileged local database account. File extensions and signatures must match. Image parsing limits pixel count and PDF checks require a trailer. The database stores attachment bytes. Download as untrusted content. Avoid exposing the demo, broker or Mailpit outside localhost. No certification or production review has been performed.

## Local antivirus integration
For a Windows-hosted Java process, set RX_DEFENDER to the trusted absolute path of the installed MpCmdRun.exe. Leaving the property blank keeps the existing type, signature and image checks only. The standard Linux image does not include Microsoft Defender. The optional scanner uses a random temporary file after validation and before the database insert. Two active scans are permitted. A busy scanner, timeout, nonzero exit or missing file prevents acceptance. A clean sample only demonstrates that the scan path works. No live malware or adversarial samples were used.

The HTTPS fixture supplies a private CA trust context to its own client. It does not add trust to the operating system. The broker outage fixture interrupts a dedicated container, checks persistence and availability during the outage, restarts that container, then tests repeat publication of an already consumed identifier. A separate R4 test triggered one rollback after SMTP acceptance. Mailpit recorded two copies before successful recovery. The database guard prevents a duplicate after a successful commit.


## Revision 4

The direct peer limit covers failed and ongoing sign-ins. A reverse proxy may combine users into one peer. Do not trust arbitrary forwarded addresses. JSON requests need bounded content length up to 64 KiB. Live sessions recheck validity every five seconds. Offer metadata excludes conversation bodies. Keep the Defender executable local to Windows. When required, missing or failing scanners must block upload. The synthetic PNG check does not assess malware detection.
