package cc.jingtianhu.groupledger.di

import android.content.Context
import cc.jingtianhu.groupledger.data.repository.AuthRepository
import cc.jingtianhu.groupledger.data.repository.ItineraryRepository
import cc.jingtianhu.groupledger.data.repository.LedgerRepository
import cc.jingtianhu.groupledger.data.repository.PrefsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideAuthRepository(apiService: cc.jingtianhu.groupledger.data.api.ApiService): AuthRepository {
        return AuthRepository(apiService)
    }

    @Provides
    @Singleton
    fun provideItineraryRepository(apiService: cc.jingtianhu.groupledger.data.api.ApiService): ItineraryRepository {
        return ItineraryRepository(apiService)
    }

    @Provides
    @Singleton
    fun provideLedgerRepository(apiService: cc.jingtianhu.groupledger.data.api.ApiService): LedgerRepository {
        return LedgerRepository(apiService)
    }

    @Provides
    @Singleton
    fun providePrefsRepository(@ApplicationContext context: Context): PrefsRepository {
        return PrefsRepository(context)
    }
}
