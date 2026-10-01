package com.timetrace.core.data.di

/**
 * Process-wide handle to the dependency container. Broadcast receivers and foreground
 * services are created by the framework, so they cannot receive constructor arguments;
 * this is where they pick the graph up.
 */
object AppGraph {

    @Volatile
    private var instance: AppContainer? = null

    fun install(container: AppContainer) {
        instance = container
    }

    val container: AppContainer
        get() = instance ?: error("AppGraph has not been installed by the Application class")
}
