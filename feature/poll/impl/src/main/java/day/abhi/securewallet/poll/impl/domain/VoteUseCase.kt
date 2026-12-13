package day.abhi.securewallet.poll.impl.domain

import arrow.core.Either
import day.abhi.securewallet.domain.usecase.android.DeviceIdUseCase
import day.abhi.securewallet.poll.data.PollRepository
import day.abhi.securewallet.poll.data.model.PollId
import day.abhi.securewallet.poll.data.model.PollOptionId
import javax.inject.Inject

class VoteUseCase @Inject constructor(
  private val pollRepository: PollRepository,
  private val deviceIdUseCase: DeviceIdUseCase,
) {
  suspend fun vote(
    poll: PollId,
    option: PollOptionId,
  ): Either<String, Unit> {
    return pollRepository.vote(
      deviceId = deviceIdUseCase.getDeviceId(),
      poll = poll,
      option = option,
    ).onRight {
      pollRepository.setVoted(poll, voted = true)
    }
  }
}