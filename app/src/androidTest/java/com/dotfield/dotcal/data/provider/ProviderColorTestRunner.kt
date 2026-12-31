package com.dotfield.dotcal.data.provider

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner

/** Fake-provider tests must not start production sync, billing, widgets, or reminder jobs. */
class ProviderColorTestRunner : AndroidJUnitRunner() {
    override fun newApplication(cl: ClassLoader, className: String, context: Context): Application =
        super.newApplication(cl, Application::class.java.name, context)
}
