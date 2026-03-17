package org.jellyfin.androidtv.integration.engage

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.engage.service.Intents

class EngageBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent == null || context == null) return
        when (intent.action) {
            Intents.ACTION_PUBLISH_RECOMMENDATION -> {
                EngagePublisher.publishRecommendations(context)
            }
            Intents.ACTION_PUBLISH_FEATURED -> {
                // Not implemented yet
            }
            Intents.ACTION_PUBLISH_CONTINUATION -> {
                EngagePublisher.publishContinuation(context)
            }
        }
    }
}
