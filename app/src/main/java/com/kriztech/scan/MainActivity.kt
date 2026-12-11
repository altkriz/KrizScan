package com.kriztech.scan

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.kriztech.scan.util.FirebaseBridge

class MainActivity : ComponentActivity() {

    private val vm: DocViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseBridge.init(this)
        A11y.init(this)
        enableEdgeToEdge()
        handleIncomingIntent(intent)
        setContent {
            App(vm)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    /**
     * Collects single or multiple shared images/PDFs from any Android source
     * (Gallery, Google Photos, WhatsApp, Files, Downloads, Chrome, etc.),
     * deduplicating across EXTRA_STREAM, ClipData, and intent.data while preserving order,
     * and opens them directly in Simple Edit mode.
     */
    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action ?: return
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE && action != Intent.ACTION_VIEW) {
            return
        }

        val orderedUris = LinkedHashSet<Uri>()

        when (action) {
            Intent.ACTION_SEND -> {
                val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                if (streamUri != null) orderedUris.add(streamUri)
                intent.data?.let { orderedUris.add(it) }
                intent.clipData?.let { clip ->
                    for (i in 0 until clip.itemCount) {
                        clip.getItemAt(i)?.uri?.let { orderedUris.add(it) }
                    }
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val streamUris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM)
                }
                streamUris?.filterNotNull()?.forEach { orderedUris.add(it) }
                intent.clipData?.let { clip ->
                    for (i in 0 until clip.itemCount) {
                        clip.getItemAt(i)?.uri?.let { orderedUris.add(it) }
                    }
                }
            }
            Intent.ACTION_VIEW -> {
                intent.data?.let { orderedUris.add(it) }
                intent.clipData?.let { clip ->
                    for (i in 0 until clip.itemCount) {
                        clip.getItemAt(i)?.uri?.let { orderedUris.add(it) }
                    }
                }
            }
        }

        if (orderedUris.isNotEmpty()) {
            val mimeHint = intent.type
            // Clear action so activity recreation / config changes never re-import the same share batch
            intent.action = Intent.ACTION_MAIN
            FirebaseBridge.logEvent(
                "share_intent_received",
                mapOf("count" to orderedUris.size.toString(), "action" to action.substringAfterLast('.'))
            )
            vm.importSharedUris(this, orderedUris.toList(), mimeHint)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (A11y.active) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                        A11y.captureHandler?.invoke()
                    }
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onDestroy() {
        A11y.shutdown()
        super.onDestroy()
    }
}
