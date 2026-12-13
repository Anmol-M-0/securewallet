package day.abhi.securewallet.integration.message

data class BankProfile(
    val bank: BankCode,
    val displayCode: String,
    val parserCode: String,
    val senderCodes: Set<String>,
    val bodyPatterns: List<Regex>
)

@Suppress("MaxLineLength")
object BankProfiles {
    val ICICI = BankProfile(
        bank = BankCode.ICICI,
        displayCode = "ICICI",
        parserCode = "ICICI_SMS_V1",
        senderCodes = setOf("ICICIB", "ICICIBK", "ICICIT"),
        bodyPatterns = listOf(Regex("""\bICICI(?:\s+Bank)?\b""", RegexOption.IGNORE_CASE))
    )

    val ALL: List<BankProfile> = listOf(
        // Put SBI_CARD and UPI/wallet apps before parent banks for body-only fallback disambiguation.
        BankProfile(
            bank = BankCode.SBI_CARD,
            displayCode = "SBI_CARD",
            parserCode = "SBICARD_SMS_V1",
            senderCodes = setOf("SBICRD"),
            bodyPatterns = listOf(
                Regex("""\bSBI\s+Credit\s+Card\b|\bsbicard\.com\b""", RegexOption.IGNORE_CASE)
            )
        ),
        BankProfile(
            bank = BankCode.GOOGLE_PAY,
            displayCode = "GOOGLE_PAY",
            parserCode = "GPAY_SMS_V1",
            senderCodes = setOf("GPAY"),
            bodyPatterns = listOf(Regex("""\bGoogle\s+Pay\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.PHONEPE,
            displayCode = "PHONEPE",
            parserCode = "PHONEPE_SMS_V1",
            senderCodes = setOf("PHONPE"),
            bodyPatterns = listOf(Regex("""\bvia\s+PhonePe\b|\bPhonePe\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.PAYTM,
            displayCode = "PAYTM",
            parserCode = "PAYTM_SMS_V1",
            senderCodes = setOf("PAYTM", "PYTM"),
            bodyPatterns = listOf(Regex("""\bPaytm\s+UPI\s+Lite\b|\bPaytm\s+Wallet\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.AMAZON_PAY,
            displayCode = "AMAZON_PAY",
            parserCode = "AMAZON_PAY_SMS_V1",
            senderCodes = setOf("AMZPAY"),
            bodyPatterns = listOf(Regex("""\bAmazon\s+Pay\b""", RegexOption.IGNORE_CASE))
        ),
        ICICI,
        BankProfile(
            bank = BankCode.HDFC,
            displayCode = "HDFC",
            parserCode = "HDFC_SMS_V1",
            senderCodes = setOf("HDFCBK"),
            bodyPatterns = listOf(Regex("""\bHDFC(?:\s+Bank)?\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.SBI,
            displayCode = "SBI",
            parserCode = "SBI_SMS_V1",
            senderCodes = setOf("SBIUPI", "SBIINB", "SBIPSG"),
            bodyPatterns = listOf(
                Regex("""(?:\bState\s+Bank\b|\bSBI\s+Debit\s+Card\b|-SBI\b|\b1800111109\b)""", RegexOption.IGNORE_CASE)
            )
        ),
        BankProfile(
            bank = BankCode.AXIS,
            displayCode = "AXIS",
            parserCode = "AXIS_SMS_V1",
            senderCodes = setOf("AXISBK"),
            bodyPatterns = listOf(Regex("""\bAxis\s+Bank\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.KOTAK,
            displayCode = "KOTAK",
            parserCode = "KOTAK_SMS_V1",
            senderCodes = setOf("KOTAKB"),
            bodyPatterns = listOf(Regex("""\bKotak(?:\s+(?:Mahindra\s+)?Bank|\s+Card)?\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.PNB,
            displayCode = "PNB",
            parserCode = "PNB_SMS_V1",
            senderCodes = setOf("PNBSMS"),
            bodyPatterns = listOf(Regex("""(?:\bPunjab\s+National\b|-PNB\b|\b18001800\b)""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.BOB,
            displayCode = "BOB",
            parserCode = "BOB_SMS_V1",
            senderCodes = setOf("BOBSMS", "BOBTXN"),
            bodyPatterns = listOf(Regex("""\bBank\s+of\s+Baroda\b|\bBOB\s+Card\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.INDUSIND,
            displayCode = "INDUSIND",
            parserCode = "INDUSIND_SMS_V1",
            senderCodes = setOf("INDUSB"),
            bodyPatterns = listOf(Regex("""\bIndusInd(?:\s+Bank)?\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.YES_BANK,
            displayCode = "YES_BANK",
            parserCode = "YES_BANK_SMS_V1",
            senderCodes = setOf("YESBNK"),
            bodyPatterns = listOf(Regex("""\bYES\s+BANK\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.UNION_BANK,
            displayCode = "UNION_BANK",
            parserCode = "UNION_BANK_SMS_V1",
            senderCodes = setOf("UBOI", "UNIONB"),
            bodyPatterns = listOf(Regex("""\bUnion\s+Bank\s+of\s+India\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.IDFC_FIRST,
            displayCode = "IDFC_FIRST",
            parserCode = "IDFC_FIRST_SMS_V1",
            senderCodes = setOf("IDFCFB"),
            bodyPatterns = listOf(Regex("""\bIDFC\s+FIRST\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.FEDERAL,
            displayCode = "FEDERAL",
            parserCode = "FEDERAL_SMS_V1",
            senderCodes = setOf("FEDBNK"),
            bodyPatterns = listOf(Regex("""\bFederal\s+Bank\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.CANARA,
            displayCode = "CANARA",
            parserCode = "CANARA_SMS_V1",
            senderCodes = setOf("CANBNK"),
            bodyPatterns = listOf(Regex("""\bCanara\s+Bank\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.INDIAN_BANK,
            displayCode = "INDIAN_BANK",
            parserCode = "INDIAN_BANK_SMS_V1",
            senderCodes = setOf("INDBNK"),
            bodyPatterns = listOf(Regex("""\bIndian\s+Bank\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.BOI,
            displayCode = "BOI",
            parserCode = "BOI_SMS_V1",
            senderCodes = setOf("BOIIND"),
            bodyPatterns = listOf(Regex("""(?:\bBank\s+of\s+India\b|-BOI\b)""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.CENTRAL_BANK,
            displayCode = "CENTRAL_BANK",
            parserCode = "CENTRAL_BANK_SMS_V1",
            senderCodes = setOf("CENTBK"),
            bodyPatterns = listOf(Regex("""(?:\bCentral\s+Bank\s+of\s+India\b|-CBI\b)""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.RBL,
            displayCode = "RBL",
            parserCode = "RBL_SMS_V1",
            senderCodes = setOf("RBLBNK"),
            bodyPatterns = listOf(Regex("""\bRBL\s+Bank\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.AU_BANK,
            displayCode = "AU_BANK",
            parserCode = "AU_BANK_SMS_V1",
            senderCodes = setOf("AUBANK"),
            bodyPatterns = listOf(Regex("""\bAU(?:\s+Small\s+Finance)?\s+Bank\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.STANDARD_CHARTERED,
            displayCode = "STANDARD_CHARTERED",
            parserCode = "SCBANK_SMS_V1",
            senderCodes = setOf("SCBANK"),
            bodyPatterns = listOf(Regex("""\bStanChart\b|\bStandard\s+Chartered\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.HSBC,
            displayCode = "HSBC",
            parserCode = "HSBC_SMS_V1",
            senderCodes = setOf("HSBCIN"),
            bodyPatterns = listOf(Regex("""\bHSBC\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.AMEX,
            displayCode = "AMEX",
            parserCode = "AMEX_SMS_V1",
            senderCodes = setOf("AMEXIN"),
            bodyPatterns = listOf(Regex("""\bAmex\b|\bAmerican\s+Express\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.ONECARD,
            displayCode = "ONECARD",
            parserCode = "ONECARD_SMS_V1",
            senderCodes = setOf("ONECARD"),
            bodyPatterns = listOf(Regex("""\bOneCard\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.JUPITER,
            displayCode = "JUPITER",
            parserCode = "JUPITER_SMS_V1",
            senderCodes = setOf("JUPITR"),
            bodyPatterns = listOf(Regex("""\bJupiter\b""", RegexOption.IGNORE_CASE))
        ),
        BankProfile(
            bank = BankCode.FI_MONEY,
            displayCode = "FI_MONEY",
            parserCode = "FI_SMS_V1",
            senderCodes = setOf("FIBANK"),
            bodyPatterns = listOf(Regex("""\bFi\s+(?:Bank|Money|Account)\b""", RegexOption.IGNORE_CASE))
        )
    )

    val NON_ICICI: List<BankProfile> = ALL.filter { profile -> profile.bank != BankCode.ICICI }
}
