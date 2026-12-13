package day.abhi.securewallet.ui.di

import day.abhi.securewallet.ui.time.DevicePreferences
import day.abhi.securewallet.ui.time.TimeFormatter
import day.abhi.securewallet.ui.time.impl.AndroidDateTimePicker
import day.abhi.securewallet.ui.time.impl.AndroidDevicePreferences
import day.abhi.securewallet.ui.time.impl.DateTimePicker
import day.abhi.securewallet.ui.time.impl.IvyTimeFormatter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface IvyUiBindings {
    @Binds
    fun timeFormatter(impl: IvyTimeFormatter): TimeFormatter

    @Binds
    fun deviceTimePreferences(impl: AndroidDevicePreferences): DevicePreferences

    @Binds
    fun dateTimePicker(impl: AndroidDateTimePicker): DateTimePicker
}