# SecureWallet Integration Layer (`:shared:integration`)

Lightweight, privacy-first input integration layer for SecureWallet.

## Architecture

```text
Input Sources
  ├── ManualMessageImportSource (user-initiated paste/import; active now)
  ├── SmsReceiverPort (Android SMS adapter interface; deferred pending Google Play policy approval)
  └── Future DocumentIntegration (e.g., Docling for PDFs/receipts; separate source)
          │
          ▼
MessageIntegration Pipeline
  1. Consent & enablement check (MessageIntegrationStore)
  2. BankDetector (TRAI DLT 6-char sender IDs with -T/-S suffixes + body fallback)
  3. ParserRegistry -> BankMessageParser (IciciBankSmsParser & ProfileBankSmsParser via CommonBankSmsExtractor)
     └── FallbackMessageInterpreter (NoOp today; future on-device schema-constrained LLM)
  4. Status filter (FAILED / PENDING routed to NonCompleted, never posted to ledger)
  5. TransactionValidator (amount > 0, valid 3-letter currency, non-invented date)
  6. TransactionDeduplicator (reference / platform key / message fingerprint)
  7. TransactionNormalizer -> TransactionIngestionGateway -> TransactionRepository
```

## Supported Financial SMS Profiles

`BankProfiles` (`BankProfile.kt`) and `CommonBankSmsExtractor` (`CommonBankSmsParser.kt`) share one deterministic parsing engine across:
- **Major Indian banks**: ICICI (`ICICIB`), HDFC (`HDFCBK`), SBI (`SBIUPI`, `SBIINB`, `SBIPSG`), Axis (`AXISBK`), Kotak (`KOTAKB`), PNB (`PNBSMS`), Bank of Baroda (`BOBSMS`, `BOBTXN`), IndusInd (`INDUSB`), Yes Bank (`YESBNK`), Union Bank (`UBOI`, `UNIONB`), IDFC FIRST (`IDFCFB`), Federal (`FEDBNK`), Canara (`CANBNK`), Indian Bank (`INDBNK`), Bank of India (`BOIIND`), Central Bank (`CENTBK`), RBL (`RBLBNK`), AU Bank (`AUBANK`).
- **Foreign & card issuers**: Standard Chartered (`SCBANK`), HSBC (`HSBCIN`), Amex (`AMEXIN`), SBI Card (`SBICRD`), OneCard (`ONECARD`), Jupiter (`JUPITR`), Fi (`FIBANK`).
- **UPI/wallet alerts**: Google Pay (`GPAY`), PhonePe (`PHONPE`), Paytm (`PAYTM`, `PYTM`), Amazon Pay (`AMZPAY`).
- **Non-spend filters**: OTPs, promos, balance alerts, E-Mandate pre-debit alerts, credit card bill statements, EMI conversion alerts, and cheque bounce notices.

## Privacy & Policy Boundaries

- **Local-only**: No bank message content is ever transmitted off-device.
- **No sensitive logging**: Raw SMS bodies, account suffixes, UPI references, and amounts are never logged.
- **No raw SMS retention**: Original message text is discarded after parsing; only normalized `Transaction` fields and SHA-256 deduplication keys are stored.
- **Google Play SMS permissions deferred**: `READ_SMS` and `RECEIVE_SMS` are intentionally NOT declared in `AndroidManifest.xml`, and no `NotificationListenerService` or `AccessibilityService` workarounds are used.
- **No LLM or Docling runtime bundled**: Parsing is 100% deterministic. `FallbackMessageInterpreter` and `IntegrationSourceType.FUTURE_DOCUMENT` define clean extension seams without adding model runtimes or Python dependencies.

## How to Add Another Bank Parser

1. **Add the bank enum** in `BankCode` (`MessageModels.kt`).
2. **Add a `BankProfile` entry** in `BankProfiles.ALL` (`BankProfile.kt`) with TRAI DLT 6-character sender IDs and body patterns; `DefaultBankDetector` and `IntegrationModule` automatically pick it up via `ProfileBankSmsParser`.
3. **For bank-specific overrides**, implement `BankMessageParser` with `version = 2` (or higher) and bind it `@IntoSet` in `IntegrationModule`—`ParserRegistry` resolves the highest-version matching parser without changing `MessageIntegration`, validation, deduplication, or `TransactionRepository`.
4. **Add unit test fixtures and tests** under `shared/integration/src/test/...`.
