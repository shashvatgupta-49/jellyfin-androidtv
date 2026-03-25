package org.jellyfin.androidtv.publish

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.engage.service.Intents

class EngageBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent == null || context == null) return
        when (intent.action) {
            Intents.ACTION_PUBLISH_RECOMMENDATION -> {
                EngagePublisher.publishRecommendationsOneTime(context)
            }
            Intents.ACTION_PUBLISH_CONTINUATION -> {
                EngagePublisher.publishContinuationOneTime(context)
            }
        }
    }
}
