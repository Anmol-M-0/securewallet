package day.abhi.securewallet.data.repository.fake

import day.abhi.securewallet.base.TestDispatchersProvider
import day.abhi.securewallet.data.DataObserver
import day.abhi.securewallet.data.repository.RepositoryMemoFactory
import org.jetbrains.annotations.VisibleForTesting

@VisibleForTesting
fun fakeRepositoryMemoFactory(): RepositoryMemoFactory = RepositoryMemoFactory(
    dataObserver = DataObserver(),
    dispatchers = TestDispatchersProvider
)