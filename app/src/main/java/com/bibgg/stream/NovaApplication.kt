package com.bibgg.stream

import android.app.Application
import com.bibgg.stream.extractor.AndroidDownloader
import org.schabi.newpipe.extractor.NewPipe

class NovaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NewPipe.init(AndroidDownloader())
    }
}
