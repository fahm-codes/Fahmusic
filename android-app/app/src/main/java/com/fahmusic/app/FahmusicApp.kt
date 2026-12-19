package com.fahmusic.app

import android.app.Application
import com.fahmusic.app.data.OkHttpDownloader
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.localization.Localization

class FahmusicApp : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching {
            NewPipe.init(OkHttpDownloader.instance, Localization("BD", "bn"))
        }
    }
}
