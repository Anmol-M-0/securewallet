package day.abhi.securewallet.poll.impl.di

import day.abhi.securewallet.poll.data.PollRepository
import day.abhi.securewallet.poll.impl.data.PollRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class PollModule {
  @Binds
  abstract fun bindPollRepository(impl: PollRepositoryImpl): PollRepository
}