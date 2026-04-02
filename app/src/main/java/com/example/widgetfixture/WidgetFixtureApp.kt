package com.example.widgetfixture

import android.app.Application
import com.example.widgetfixture.widget.WidgetUpdateWorker

class WidgetFixtureApp : Application() {
    override fun onCreate() {
        super.onCreate()
        WidgetUpdateWorker.enqueuePeriodic(this)
    }
}
