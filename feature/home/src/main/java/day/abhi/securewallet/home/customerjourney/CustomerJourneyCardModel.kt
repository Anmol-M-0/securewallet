package day.abhi.securewallet.home.customerjourney

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import day.abhi.securewallet.base.time.TimeProvider
import day.abhi.securewallet.design.l0_system.Gradient
import day.abhi.securewallet.domain.RootScreen
import day.abhi.securewallet.legacy.SecureWalletCtx
import day.abhi.securewallet.navigation.Navigation
import day.abhi.securewallet.poll.data.PollRepository

@Immutable
data class CustomerJourneyCardModel(
    val id: String,
    @Suppress("MaximumLineLength", "ParameterWrapping", "MaxLineLength", "ParameterListWrapping")
    val condition: suspend (trnCount: Long, plannedPaymentsCount: Long, ivyContext: SecureWalletCtx, deps: CustomerJourneyDeps) -> Boolean,
    val title: String,
    val description: String,
    val cta: String?,
    @DrawableRes val ctaIcon: Int,

    val hasDismiss: Boolean = true,

    val background: Gradient,
    val onAction: (Navigation, SecureWalletCtx, RootScreen) -> Unit
)

@Immutable
data class CustomerJourneyDeps(
    val pollRepository: PollRepository,
    val timeProvider: TimeProvider,
)
