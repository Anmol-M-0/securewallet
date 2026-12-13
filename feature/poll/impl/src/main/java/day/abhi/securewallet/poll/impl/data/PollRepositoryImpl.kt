package day.abhi.securewallet.poll.impl.data

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import arrow.core.Either
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import day.abhi.securewallet.data.datastore.IvyDataStore
import day.abhi.securewallet.domain.usecase.android.DeviceId
import day.abhi.securewallet.poll.data.PollRepository
import day.abhi.securewallet.poll.data.model.PollId
import day.abhi.securewallet.poll.data.model.PollOptionId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

class PollRepositoryImpl @Inject constructor(
  private val dataStore: IvyDataStore
) : PollRepository {
  override suspend fun hasVoted(poll: PollId): Boolean {
    return dataStore.data.map { it[votedKey(poll)] ?: false }.first()
  }

  override suspend fun setVoted(poll: PollId, voted: Boolean) {
    dataStore.edit {
      it[votedKey(poll)] = voted
    }
  }

  override suspend fun vote(
    deviceId: DeviceId,
    poll: PollId,
    option: PollOptionId
  ): Either<String, Unit> = suspendCoroutine { cont ->
    // Define a reference to the document using the deviceId as its ID
    val voteDocRef = Firebase.firestore
      .collection("polls")
      .document(poll.id)
      .collection("votes")
      .document(deviceId.value)

    // Prepare the data for the vote
    val voteData = mapOf(
      "option" to option.value,
      "timestamp" to FieldValue.serverTimestamp() // Good practice to store a timestamp
    )

    // Use .set() to create or overwrite the document with the specific ID
    voteDocRef.set(voteData)
      .addOnSuccessListener {
        cont.resume(Either.Right(Unit))
      }
      .addOnFailureListener { e ->
        val message = e.message ?: "null message"
        cont.resume(Either.Left("FireStore - $message"))
      }
  }

  private fun votedKey(poll: PollId): Preferences.Key<Boolean> {
    return booleanPreferencesKey("poll.${poll.id}_voted")
  }
}