package com.example.noteprovider

import android.app.Application
import androidx.appfunctions.service.AppFunctionConfiguration

class NoteApplication : Application(), AppFunctionConfiguration.Provider {
    override val appFunctionConfiguration: AppFunctionConfiguration
        get() = AppFunctionConfiguration.Builder()
            .addEnclosingClassFactory(NoteAppFunctionService::class.java) { NoteAppFunctionService() }
            .build()
}
