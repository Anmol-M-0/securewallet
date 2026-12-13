package day.abhi.securewallet.integration.message

import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class IndianBanksSmsParserTest {

    private lateinit var detector: DefaultBankDetector
    private lateinit var registry: ParserRegistry

    @Before
    fun setup() {
        detector = DefaultBankDetector()
        val parsers = buildSet {
            add(IciciBankSmsParser())
            addAll(BankProfiles.NON_ICICI.map(::ProfileBankSmsParser))
        }
        registry = ParserRegistry(parsers)
    }

    @Test
    fun `parses hdfc upi debit, card spend, and imps credit`() {
        val debit = parseSingle(
            sender = "VM-HDFCBK-T",
            body = "Sent Rs.450.00 From HDFC Bank A/c *1234 To SWIGGY On 26/08/26 " +
                "Ref 418212345678 Not You? Call 18002586161"
        )
        debit.bank shouldBe "HDFC"
        debit.direction shouldBe TransactionDirection.DEBIT
        debit.amountMinor shouldBe 45_000L
        debit.accountSuffix shouldBe "1234"
        debit.counterparty shouldBe "SWIGGY"
        debit.bankReference shouldBe "418212345678"
        debit.transactionDate shouldBe LocalDate.of(2026, 8, 26)

        val card = parseSingle(
            sender = "AD-HDFCBK-S",
            body = "Spent Rs.1,299.00 On HDFC Bank Card 5678 At AMAZON " +
                "On 2026-08-26:12:34:56. Avl bal: Rs.45,000.00"
        )
        card.direction shouldBe TransactionDirection.DEBIT
        card.amountMinor shouldBe 129_900L
        card.accountSuffix shouldBe "5678"
        card.counterparty shouldBe "AMAZON"
        card.paymentMethod shouldBe "CARD"
        card.transactionDate shouldBe LocalDate.of(2026, 8, 26)

        val credit = parseSingle(
            sender = "HDFCBK",
            body = "Credit Alert! Rs.15,000.00 credited to HDFC Bank A/c XX1234 on 26-08-26 " +
                "by a/c linked to VPA user@okaxis (IMPS Ref No 418212345678)."
        )
        credit.direction shouldBe TransactionDirection.CREDIT
        credit.amountMinor shouldBe 1_500_000L
        credit.accountSuffix shouldBe "1234"
        credit.counterparty shouldBe "user@okaxis"
        credit.paymentMethod shouldBe "IMPS"
        credit.bankReference shouldBe "418212345678"
        credit.transactionDate shouldBe LocalDate.of(2026, 8, 26)
    }

    @Test
    fun `parses sbi upi, neft credit, and debit card spend`() {
        val upi = parseSingle(
            sender = "VM-SBIUPI-T",
            body = "Dear UPI user A/C X1234 debited by 450.0 on date 26Aug26 trf to SWIGGY " +
                "Refno 418212345678. If not u? call 1800111109. -SBI"
        )
        upi.bank shouldBe "SBI"
        upi.direction shouldBe TransactionDirection.DEBIT
        upi.amountMinor shouldBe 45_000L
        upi.accountSuffix shouldBe "1234"
        upi.counterparty shouldBe "SWIGGY"
        upi.paymentMethod shouldBe "UPI"
        upi.bankReference shouldBe "418212345678"
        upi.transactionDate shouldBe LocalDate.of(2026, 8, 26)

        val neft = parseSingle(
            sender = "AD-SBIINB-S",
            body = "Your A/C XXXXX123456 Credited INR 25,000.00 on 26/08/26 " +
                "-Deposit by transfer from ACME CORP. Avl Bal INR 82,450.50-SBI"
        )
        neft.direction shouldBe TransactionDirection.CREDIT
        neft.amountMinor shouldBe 2_500_000L
        neft.accountSuffix shouldBe "123456"
        neft.counterparty shouldBe "ACME CORP"
        neft.transactionDate shouldBe LocalDate.of(2026, 8, 26)

        val card = parseSingle(
            sender = "SBIPSG",
            body = "Thank you for using SBI Debit Card X1234 for a purchase worth Rs599.00 " +
                "on POS 123456 at FLIPKART on 26Aug26."
        )
        card.direction shouldBe TransactionDirection.DEBIT
        card.amountMinor shouldBe 59_900L
        card.accountSuffix shouldBe "1234"
        card.counterparty shouldBe "FLIPKART"
        card.paymentMethod shouldBe "CARD"
        card.transactionDate shouldBe LocalDate.of(2026, 8, 26)
    }

    @Test
    fun `parses axis and kotak templates`() {
        val axisDebit = parseSingle(
            sender = "VM-AXISBK-T",
            body = "INR 450.00 debited from A/c no. XX1234 on 26-08-26 14:22:10 IST. " +
                "Info: UPI/P2M/418212345678/SWIGGY. Avl bal: INR 32,100.00 - Axis Bank"
        )
        axisDebit.bank shouldBe "AXIS"
        axisDebit.counterparty shouldBe "SWIGGY"
        axisDebit.paymentMethod shouldBe "UPI"
        axisDebit.bankReference shouldBe "418212345678"

        val axisCredit = parseSingle(
            sender = "AXISBK",
            body = "INR 50,000.00 credited to A/c no. XX1234 on 26-08-26 10:05:12 IST. " +
                "Info: NEFT/N123456789/SALARY. Avl bal: INR 82,100.00 - Axis Bank"
        )
        axisCredit.direction shouldBe TransactionDirection.CREDIT
        axisCredit.counterparty shouldBe "SALARY"
        axisCredit.paymentMethod shouldBe "NEFT"
        axisCredit.bankReference shouldBe "N123456789"

        val kotakCard = parseSingle(
            sender = "VM-KOTAKB-T",
            body = "Thank you for using Kotak Card XX5678 for Rs.1,200.00 at MYNTRA on 26-08-26. " +
                "Avl limit Rs.1,10,000.00."
        )
        kotakCard.bank shouldBe "KOTAK"
        kotakCard.direction shouldBe TransactionDirection.DEBIT
        kotakCard.amountMinor shouldBe 120_000L
        kotakCard.counterparty shouldBe "MYNTRA"

        val kotakCredit = parseSingle(
            sender = "KOTAKB",
            body = "Received Rs.5,000.00 in your Kotak Bank AC X1234 by UPI from sender@okicici " +
                "on 26-08-26 (Ref no 418212345678)."
        )
        kotakCredit.direction shouldBe TransactionDirection.CREDIT
        kotakCredit.counterparty shouldBe "sender@okicici"
        kotakCredit.bankReference shouldBe "418212345678"
    }

    @Test
    fun `parses pnb, bob, indusind, yes, union, idfc, and federal templates`() {
        val pnb = parseSingle(
            "PNBSMS",
            "A/c XXXXXXXX1234 debited with INR 450.00 on 26-08-26 14:22:10 " +
                "thru UPI/418212345678/SWIGGY. Bal INR 42,100.50. Not you? Call 18001800 -PNB"
        )
        pnb.bank shouldBe "PNB"
        pnb.counterparty shouldBe "SWIGGY"
        pnb.bankReference shouldBe "418212345678"

        val bob = parseSingle(
            "BOBSMS",
            "Rs.450.00 Dr. from A/C XXXXXX1234 and Cr. to swiggy@paytm (UPI Ref:418212345678) " +
                "on 26-08-2026 14:22:10. AvlBal:Rs35,200.00 -Bank of Baroda"
        )
        bob.bank shouldBe "BOB"
        bob.direction shouldBe TransactionDirection.DEBIT
        bob.counterparty shouldBe "swiggy@paytm"
        bob.bankReference shouldBe "418212345678"

        val indusind = parseSingle(
            "INDUSB",
            "Your A/C XX1234 is debited with INR 450.00 on 26-08-26 " +
                "towards UPI/418212345678/SWIGGY. Avl Bal is INR 28,450.00 - IndusInd Bank"
        )
        indusind.bank shouldBe "INDUSIND"
        indusind.counterparty shouldBe "SWIGGY"

        val yesBank = parseSingle(
            "YESBNK",
            "INR 450.00 debited from A/c XX1234 on 26-AUG-2026 at 14:22:10. " +
                "Info: UPI/418212345678/SWIGGY. Avl Bal INR 19,800.00 - YES BANK"
        )
        yesBank.bank shouldBe "YES_BANK"
        yesBank.counterparty shouldBe "SWIGGY"

        val union = parseSingle(
            "UBOI",
            "A/c *1234 Debited for Rs:450.00 on 26-08-2026 14:22:10 by UPI/418212345678. " +
                "Avl Bal Rs:24,600.00 -Union Bank of India"
        )
        union.bank shouldBe "UNION_BANK"
        union.amountMinor shouldBe 45_000L
        union.bankReference shouldBe "418212345678"

        val idfc = parseSingle(
            "IDFCFB",
            "Your A/C XXXXXX1234 is debited by INR 450.00 on 26/08/26 14:22. " +
                "Info: UPI/418212345678/SWIGGY. New Bal: INR 51,200.00 -IDFC FIRST Bank"
        )
        idfc.bank shouldBe "IDFC_FIRST"
        idfc.counterparty shouldBe "SWIGGY"

        val federal = parseSingle(
            "FEDBNK",
            "Rs 450.00 debited from your A/c XX1234 on 26AUG2026 14:22:10 via UPI " +
                "to SWIGGY (Ref 418212345678). Bal: Rs 18,900.00 -Federal Bank"
        )
        federal.bank shouldBe "FEDERAL"
        federal.counterparty shouldBe "SWIGGY"
        federal.transactionDate shouldBe LocalDate.of(2026, 8, 26)
    }

    @Test
    fun `parses remaining public private foreign and fintech card issuers`() {
        val canara = parseSingle(
            "CANBNK",
            "INR 12,000.00 has been CREDITED to your account XXXXX1234 on 26/08/2026 " +
                "towards NEFT/N123456789. Avl Bal INR 44,450.00 - Canara Bank"
        )
        canara.bank shouldBe "CANARA"
        canara.direction shouldBe TransactionDirection.CREDIT
        canara.paymentMethod shouldBe "NEFT"
        canara.bankReference shouldBe "N123456789"

        val indianBank = parseSingle(
            "INDBNK",
            "Your A/c XXXXX1234 is debited with Rs. 450.00 on 26-08-2026 " +
                "by UPI/418212345678/SWIGGY. Avl Bal is Rs. 19,200.00 - Indian Bank"
        )
        indianBank.bank shouldBe "INDIAN_BANK"
        indianBank.counterparty shouldBe "SWIGGY"

        val boi = parseSingle(
            "BOIIND",
            "Rs.450.00 Debited from your A/c XX1234 on 26-08-26 by UPI Ref 418212345678. " +
                "Avl Bal Rs.27,800.00 -BOI"
        )
        boi.bank shouldBe "BOI"

        val central = parseSingle(
            "CENTBK",
            "Your A/c XXXXX1234 is Debited by Rs.450.00 on 26/08/26 14:22:10 " +
                "via UPI/418212345678. Clear Bal is Rs.15,300.00 -CBI"
        )
        central.bank shouldBe "CENTRAL_BANK"

        val rbl = parseSingle(
            "RBLBNK",
            "INR 1,450.00 spent on RBL Bank Credit Card ending 5678 at BOOKMYSHOW " +
                "on 26-08-2026 19:40:00. Avl Limit: INR 68,550.00."
        )
        rbl.bank shouldBe "RBL"
        rbl.accountSuffix shouldBe "5678"
        rbl.counterparty shouldBe "BOOKMYSHOW"

        val au = parseSingle(
            "AUBANK",
            "INR 450.00 debited from A/c XX1234 on 26-08-2026 via UPI Ref 418212345678 " +
                "to SWIGGY. Avl Bal: INR 41,000.00 - AU Bank"
        )
        au.bank shouldBe "AU_BANK"
        au.counterparty shouldBe "SWIGGY"

        val sc = parseSingle(
            "SCBANK",
            "Thank you for using StanChart Credit Card No. XX5678 on 26/08/26 " +
                "for INR 3,200.00 at STARBUCKS. Available Credit Limit is INR 1,85,000.00."
        )
        sc.bank shouldBe "STANDARD_CHARTERED"
        sc.direction shouldBe TransactionDirection.DEBIT
        sc.counterparty shouldBe "STARBUCKS"

        val hsbc = parseSingle(
            "HSBCIN",
            "Your HSBC Credit Card ending 5678 has been used at ZOMATO for INR 850.00 " +
                "on 26/08/2026. Available limit: INR 2,10,000.00."
        )
        hsbc.bank shouldBe "HSBC"
        hsbc.direction shouldBe TransactionDirection.DEBIT
        hsbc.counterparty shouldBe "ZOMATO"

        val amex = parseSingle(
            "AMEXIN",
            "Alert: Your Amex Card ending 5678 was charged INR 4,500.00 at TAJ HOTELS " +
                "on 26/08/26. If not you, call 18004192122."
        )
        amex.bank shouldBe "AMEX"
        amex.counterparty shouldBe "TAJ HOTELS"

        val sbiCard = parseSingle(
            "SBICRD",
            "Rs.1,299.00 spent on your SBI Credit Card ending 5678 at AMAZON " +
                "on 26/08/26. Trxn. not done by you? Report at https://sbicard.com"
        )
        sbiCard.bank shouldBe "SBI_CARD"
        sbiCard.counterparty shouldBe "AMAZON"

        val oneCard = parseSingle(
            "ONECARD",
            "You spent Rs. 650.00 on your OneCard ending 5678 at BLINKIT on 26-08-2026 11:15:00."
        )
        oneCard.bank shouldBe "ONECARD"
        oneCard.counterparty shouldBe "BLINKIT"

        val jupiter = parseSingle(
            "JUPITR",
            "Sent Rs.450.00 from your Jupiter A/c XX1234 to SWIGGY via UPI Ref 418212345678 " +
                "on 26-08-26. Bal: Rs.12,400.00."
        )
        jupiter.bank shouldBe "JUPITER"
        jupiter.counterparty shouldBe "SWIGGY"
    }

    @Test
    fun `parses upi app wallet alerts, forex spend, atm, ach, and ignores non-spend alerts`() {
        val gpay = parseSingle(
            "GPAY",
            "You paid ₹450.00 to SWIGGY using HDFC Bank A/c XX1234. " +
                "UPI Ref No: 418212345678 - Google Pay"
        )
        gpay.bank shouldBe "GOOGLE_PAY"
        gpay.amountMinor shouldBe 45_000L
        gpay.counterparty shouldBe "SWIGGY"
        gpay.transactionDate shouldBe null

        val amazonPay = parseSingle(
            "AMZPAY",
            "Rs.499.00 debited from your Amazon Pay Balance for order #402-1234567-8901234 " +
                "on 26-Aug-2026. Updated balance: Rs.1,201.00."
        )
        amazonPay.bank shouldBe "AMAZON_PAY"
        amazonPay.amountMinor shouldBe 49_900L
        amazonPay.transactionDate shouldBe LocalDate.of(2026, 8, 26)
        amazonPay.counterparty shouldBe "order #402-1234567-8901234"

        val forex = parseSingle(
            "HDFCBK",
            "Spent USD 25.00 (approx INR 2,120.50) on HDFC Bank Card 5678 at OPENAI " +
                "on 26-08-26. Avl bal: Rs.42,879.50."
        )
        forex.currency shouldBe "USD"
        forex.amountMinor shouldBe 2_500L
        forex.counterparty shouldBe "OPENAI"

        val atm = parseSingle(
            "HDFCBK",
            "Rs.5,000.00 withdrawn from A/c XX1234 at ATM ID ABCD1234 " +
                "on 26-08-26 18:05:00. Avl Bal: Rs.40,000.00."
        )
        atm.direction shouldBe TransactionDirection.DEBIT
        atm.paymentMethod shouldBe "ATM"
        atm.amountMinor shouldBe 500_000L

        val ach = parseSingle(
            "HDFCBK",
            "A/c XX1234 debited with INR 5,000.00 on 26-08-26 " +
                "towards ACH/ZERODHA BROKING/123456789. Avl Bal: INR 35,000.00."
        )
        ach.paymentMethod shouldBe "ACH"
        ach.counterparty shouldBe "ZERODHA BROKING"
        ach.bankReference shouldBe "123456789"

        val emiResult = parseRaw(
            "HDFCBK",
            "Your transaction of Rs.18,000.00 at APPLE INDIA on HDFC Bank Card 5678 " +
                "has been converted into a 6-month EMI of Rs.3,120.00/month."
        )
        emiResult shouldBe BankParseResult.Ignored(IgnoreReason.NON_TRANSACTIONAL)

        val chequeBounce = parseRaw(
            "HDFCBK",
            "Cheque No. 004512 for Rs.25,000.00 presented on A/c XX1234 " +
                "has been returned unpaid due to Insufficient Funds."
        )
        chequeBounce shouldBe BankParseResult.Ignored(IgnoreReason.NON_TRANSACTIONAL)
    }

    private fun parseSingle(sender: String, body: String): ParsedBankTransaction {
        return parseRaw(sender, body)
            .shouldBeInstanceOf<BankParseResult.Parsed>()
            .transaction
    }

    private fun parseRaw(sender: String, body: String): BankParseResult {
        val message = incomingSms(body = body, sender = sender)
        val detection = detector.detect(message)
        val parser = registry.resolve(message, detection).first()
        return parser.parse(message)
    }
}
