package com.ellery.finder

import android.app.Activity
import android.os.Bundle
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

/** Opens Google's scanner (no camera permission needed), reads the waybill QR and sends the customer to the floating panel. */
class ScanActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val opts = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
        GmsBarcodeScanning.getClient(this, opts).startScan()
            .addOnSuccessListener { code ->
                val raw = code.rawValue ?: ""
                Thread {
                    try { FloatService.deliver(Api.scan(this, raw)) } catch (e: Exception) { FloatService.say(e.message ?: "Scan failed") }
                    runOnUiThread { finish() }
                }.start()
            }
            .addOnCanceledListener { finish() }
            .addOnFailureListener { FloatService.say("The scanner is not available: " + (it.message ?: "")); finish() }
    }
}
