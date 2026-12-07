package ucb.playswap

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import ucb.playswap.core.config.AndroidPush
import ucb.playswap.di.initKoinAndroid

class MainApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        initKoinAndroid(this)
        AndroidPush.start(this, CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate))
    }
}
