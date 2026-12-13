package day.abhi.securewallet.integration.message

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import day.abhi.securewallet.data.model.primitive.AssetCode
import day.abhi.securewallet.data.model.primitive.PositiveDouble
import java.math.BigDecimal
import javax.inject.Inject

interface TransactionValidator {
    fun validate(parsed: ParsedBankTransaction): Either<List<ValidationError>, ValidatedBankTransaction>
}

class DefaultTransactionValidator @Inject constructor() : TransactionValidator {

    override fun validate(
        parsed: ParsedBankTransaction
    ): Either<List<ValidationError>, ValidatedBankTransaction> {
        val errors = mutableListOf<ValidationError>()

        val amountMajor = if (parsed.amountMinor <= 0L) {
            errors.add(ValidationError.INVALID_AMOUNT)
            null
        } else {
            val major = BigDecimal.valueOf(parsed.amountMinor)
                .movePointLeft(MINOR_DECIMAL_PLACES)
                .toDouble()
            PositiveDouble.from(major).getOrNull().also { validated ->
                if (validated == null) {
                    errors.add(ValidationError.INVALID_AMOUNT)
                }
            }
        }

        val assetCode = validateCurrency(parsed.currency).also { validated ->
            if (validated == null) {
                errors.add(ValidationError.INVALID_CURRENCY)
            }
        }

        val transactionDate = parsed.transactionDate
        if (transactionDate == null) {
            errors.add(ValidationError.MISSING_TRANSACTION_DATE)
        } else if (transactionDate.year < MIN_VALID_YEAR || transactionDate.year > MAX_VALID_YEAR) {
            errors.add(ValidationError.INVALID_TRANSACTION_DATE)
        }

        val validated = buildValidated(
            parsed = parsed,
            amountMajor = amountMajor,
            assetCode = assetCode,
            transactionDate = transactionDate
        )
        return if (errors.isEmpty() && validated != null) {
            validated.right()
        } else {
            errors.toList().left()
        }
    }

    private fun buildValidated(
        parsed: ParsedBankTransaction,
        amountMajor: PositiveDouble?,
        assetCode: AssetCode?,
        transactionDate: java.time.LocalDate?
    ): ValidatedBankTransaction? {
        if (amountMajor == null || assetCode == null || transactionDate == null) {
            return null
        }
        return ValidatedBankTransaction(
            source = parsed.source,
            bank = parsed.bank,
            accountSuffix = parsed.accountSuffix,
            direction = parsed.direction,
            amountMinor = parsed.amountMinor,
            amountMajor = amountMajor,
            currency = assetCode,
            transactionDate = transactionDate,
            counterparty = parsed.counterparty,
            paymentMethod = parsed.paymentMethod,
            bankReference = parsed.bankReference,
            status = parsed.status,
            parser = parsed.parser
        )
    }

    private fun validateCurrency(rawCurrency: String): AssetCode? {
        val trimmed = rawCurrency.trim()
        return if (trimmed.length != ISO_CURRENCY_LENGTH || !trimmed.all { ch -> ch.isLetter() }) {
            null
        } else {
            AssetCode.from(trimmed).getOrNull()
        }
    }

    private companion object {
        const val MINOR_DECIMAL_PLACES = 2
        const val ISO_CURRENCY_LENGTH = 3
        const val MIN_VALID_YEAR = 2000
        const val MAX_VALID_YEAR = 2100
    }
}
