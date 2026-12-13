package day.abhi.securewallet.poll.data

import arrow.core.Either
import day.abhi.securewallet.domain.usecase.android.DeviceId
import day.abhi.securewallet.poll.data.model.PollId
import day.abhi.securewallet.poll.data.model.PollOptionId

interface PollRepository {
  suspend fun hasVoted(poll: PollId): Boolean
  suspend fun setVoted(poll: PollId, voted: Boolean)
  suspend fun vote(
    deviceId: DeviceId,
    poll: PollId,
    option: PollOptionId
  ): Either<String, Unit>
}