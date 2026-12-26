package com.saku.finance

import android.app.Application
import com.saku.finance.data.local.PreferencesStore
import com.saku.finance.data.local.SakuDatabase
import com.saku.finance.data.repository.FinanceRepository

class SakuApplication : Application() {
    val database: SakuDatabase by lazy { SakuDatabase.getInstance(this) }
    val preferencesStore: PreferencesStore by lazy { PreferencesStore(this) }
    val repository: FinanceRepository by lazy { FinanceRepository(database, preferencesStore) }
}
