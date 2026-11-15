package io.github.bookspirit.knowledge

import android.app.Application

class KnowledgeApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.configureImageLoader()
        container.start()
    }
}
