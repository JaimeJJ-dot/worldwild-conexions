package com.worldwild.conexions

import android.content.Context
import android.util.Log
import com.google.android.gms.nearby.Nearby
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

object DependencySmokeTest {
    private const val TAG = "DependencySmokeTest"

    fun runTest(context: Context) {
        try {
            // 1. Nearby Connections Client
            val connectionsClient = Nearby.getConnectionsClient(context)
            if (connectionsClient != null) {
                Log.d(TAG, "Nearby Connections: OK")
            } else {
                Log.e(TAG, "Nearby Connections: FAILED (null)")
            }

            // 2. ML Kit Translate Client
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(TranslateLanguage.SPANISH)
                .build()
            val translator = Translation.getClient(options)
            if (translator != null) {
                Log.d(TAG, "ML Kit Translate: OK")
            } else {
                Log.e(TAG, "ML Kit Translate: FAILED (null)")
            }

            // 3. Play Services Code Scanner Client
            val scanner = GmsBarcodeScanning.getClient(context)
            if (scanner != null) {
                Log.d(TAG, "GMS Code Scanner: OK")
            } else {
                Log.e(TAG, "GMS Code Scanner: FAILED (null)")
            }

            // 4. ZXing QRCodeWriter
            val qrWriter = QRCodeWriter()
            val bitMatrix = qrWriter.encode("WorldWildConexions", BarcodeFormat.QR_CODE, 200, 200)
            if (bitMatrix != null) {
                Log.d(TAG, "ZXing QRCodeWriter: OK")
            } else {
                Log.e(TAG, "ZXing QRCodeWriter: FAILED (null)")
            }

        } catch (e: Exception) {
            Log.e(TAG, "Smoke test exception: ${e.message}", e)
        }
    }
}
