package com.shahrazad

import com.lagradost.cloudstream3.plugins.CloudstreamPlugin
import com.lagradost.cloudstream3.plugins.Plugin
import android.content.Context

@CloudstreamPlugin
class AkwamProPlugin : Plugin() {
    override fun load(context: Context) {
        registerMainAPI(AkwamPro())
    }
}
