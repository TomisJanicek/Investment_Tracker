package cz.tomasjanicek.investment_tracker.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import cz.tomasjanicek.investment_tracker.data.local.InvestmentDatabase
import cz.tomasjanicek.investment_tracker.data.local.MIGRATION_2_3
import cz.tomasjanicek.investment_tracker.data.local.dao.PortfolioDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): InvestmentDatabase {
        return Room.databaseBuilder(
            context,
            InvestmentDatabase::class.java,
            "investment_tracker.db"
        )
        .addMigrations(MIGRATION_2_3)
        .fallbackToDestructiveMigration()
        .build()
    }

    @Provides
    @Singleton
    fun providePortfolioDao(database: InvestmentDatabase): PortfolioDao {
        return database.dao
    }

    @Provides
    @Singleton
    fun provideSettingsDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create {
            context.preferencesDataStoreFile("investment_settings")
        }
}
