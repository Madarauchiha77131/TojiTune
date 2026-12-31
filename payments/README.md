# TojiTune payment service

Run with Python 3.11+ and a persistent private directory. Test locally with `python -m unittest -v` from this directory. The tests use synthetic notifications. No live FamPay email has been validated.

## Before enabling checkout

1. Confirm the account permits commercial collections and sends timely, authenticated incoming-credit messages. Use a dedicated Gmail inbox with IMAP and an app password stored as a server secret. Restrict access to this mailbox. Do not forward messages or let users insert messages into it.
2. Inspect Gmail's original message. The parser requires a direct exact From address, Gmail DMARC and DKIM passes aligned to that domain, an exact credit subject, an authenticated message date, and a plain-text body. Configure an anchored full-body match that distinguishes credits from debits, reversals and pending transfers. Match the **recipient** VPA and exact INR amount, and a 12-digit UTR. Keep the service off if the provider cannot supply these details. Test genuine redacted examples and negative cases before accepting money. The fixture in test_server.py illustrates the capture groups only.
3. Configure environment variables in a private service manager. Set `GMAIL`, `GMAIL_APP_PASSWORD`, `PAYMENT_FROM`, `CREDIT_SUBJECT` and `CREDIT_PATTERN`. The regex must have named groups `amount`, `upi`, `utr` and optionally `payer`. Defaults are `TOJI_UPI=Samar-madarauchiha@fam`, `PRICE_INR=50` (whole rupees), `TOJI_DB=buyers.sqlite`. Keep these stable during open orders.
4. Run `python server.py` under a restricted service user. Reverse proxy only POST /premium over HTTPS to 127.0.0.1:8090. Limit requests per IP, set timeouts, cap bodies at 1 KiB and never log authorization headers or bodies. Set TOJI_SERVER to the HTTPS origin when building Android. A reachable inbox alone does not prove a matching parser. Verify an end-to-end payment in staging first.
5. Run `python server.py admin` locally with the same database path to list buyer nicknames, payer if supplied, UTC time, INR amount, UTR, lifetime status and total verified premium revenue. Donations do not enter this ledger. Encrypt backups and restrict access to buyer data.

## Limitations

Checkout opens a 24-hour order. Buyers enter the UTR from their UPI receipt. The app polls for automatic matching while open and resumes on launch. A recovery code is a bearer credential. The server stores its digest. Save it privately after activation. A matching UTR and amount are evidence of a credit, not proof of payer identity or payment purpose. A disclosed UTR can be claimed by another open order. A same-value donation could qualify. Email does not provide reliable settlement or reversal tracking. Use signed merchant notifications with order IDs for stronger assurance. The service polls the last 100 matching inbox messages since yesterday and requires synchronized clocks. Local UI gates on an open-source client can be modified.
