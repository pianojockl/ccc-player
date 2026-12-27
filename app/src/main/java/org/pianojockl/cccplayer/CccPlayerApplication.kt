package org.pianojockl.cccplayer

import android.app.Application

class CccPlayerApplication : Application() {

    val container: AppContainer by lazy { AppContainer(this) }
}
