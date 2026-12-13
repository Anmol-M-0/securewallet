package day.abhi.securewallet.base.di

import day.abhi.securewallet.base.resource.AndroidResourceProvider
import day.abhi.securewallet.base.resource.ResourceProvider
import day.abhi.securewallet.base.threading.DispatchersProvider
import day.abhi.securewallet.base.threading.IvyDispatchersProvider
import day.abhi.securewallet.base.time.TimeConverter
import day.abhi.securewallet.base.time.TimeProvider
import day.abhi.securewallet.base.time.impl.DeviceTimeProvider
import day.abhi.securewallet.base.time.impl.StandardTimeConverter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface BaseHiltBindings {
    @Binds
    fun dispatchersProvider(impl: IvyDispatchersProvider): DispatchersProvider

    @Binds
    fun bindTimezoneProvider(impl: DeviceTimeProvider): TimeProvider

    @Binds
    fun bindTimeConverter(impl: StandardTimeConverter): TimeConverter

    @Binds
    fun resourceProvider(impl: AndroidResourceProvider): ResourceProvider
}