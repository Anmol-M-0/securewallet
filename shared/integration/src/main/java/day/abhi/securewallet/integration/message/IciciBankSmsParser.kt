package day.abhi.securewallet.integration.message

import javax.inject.Inject

class IciciBankSmsParser @Inject constructor() : BankMessageParser {

    override val bank: BankCode = BankProfiles.ICICI.bank
    override val parserCode: String = BankProfiles.ICICI.parserCode
    override val version: Int = PARSER_VERSION

    override fun supports(message: IncomingMessage, detection: BankDetectionResult): Boolean {
        return detection.bank == BankCode.ICICI
    }

    override fun parse(message: IncomingMessage): BankParseResult {
        return CommonBankSmsExtractor.parse(BankProfiles.ICICI, message)
    }

    private companion object {
        const val PARSER_VERSION = 1
    }
}
