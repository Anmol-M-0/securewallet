package day.abhi.securewallet.wallet.di

import day.abhi.securewallet.domain.AppStarter
import day.abhi.securewallet.wallet.IvyAppStarter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class AppBindingsModule {
    @Binds
    abstract fun appStarter(appStarter: IvyAppStarter): AppStarter
}
