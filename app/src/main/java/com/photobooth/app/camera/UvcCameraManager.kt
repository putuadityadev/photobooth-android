package com.photobooth.app.camera

import android.content.Context
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import timber.log.Timber

/**
 * Manager untuk mendeteksi kamera UVC eksternal via USB OTG.
 * Menggunakan Android USB Host API untuk deteksi device.
 *
 * Untuk Sony ZV-E10:
 * 1. Aktifkan USB Streaming di kamera: MENU → Camera Settings2 → USB Streaming
 * 2. Sambungkan USB-C ke HP
 * 3. Izinkan akses USB saat dialog muncul
 */
class UvcCameraManager(private val context: Context) {

    private val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager

    /**
     * Deteksi semua USB device yang terhubung.
     * Kamera UVC akan terdeteksi sebagai device dengan class 0x0E (Video).
     */
    fun getConnectedUvcDevices(): List<UsbDevice> {
        return try {
            usbManager.deviceList.values.filter { device ->
                isVideoDevice(device)
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to get USB devices")
            emptyList()
        }
    }

    /**
     * Cek apakah device adalah kamera video (UVC).
     * USB Video Class = 0x0E
     */
    private fun isVideoDevice(device: UsbDevice): Boolean {
        // Cek device class
        if (device.deviceClass == 0x0E) return true

        // Cek interface class (beberapa kamera punya device class 0x00 tapi interface class 0x0E)
        for (i in 0 until device.interfaceCount) {
            val iface = device.getInterface(i)
            if (iface.interfaceClass == 0x0E) return true
        }
        return false
    }

    /**
     * Cek apakah app sudah punya izin untuk device ini.
     */
    fun hasPermission(device: UsbDevice): Boolean = usbManager.hasPermission(device)

    /**
     * Minta izin akses ke USB device.
     */
    fun requestPermission(device: UsbDevice, pendingIntent: android.app.PendingIntent) {
        usbManager.requestPermission(device, pendingIntent)
    }

    /**
     * Dapatkan nama yang readable untuk device.
     */
    fun getDeviceLabel(device: UsbDevice): String {
        val manufacturer = device.manufacturerName ?: "Unknown"
        val product = device.productName ?: "Camera"
        return "$manufacturer $product (ID: ${device.deviceId})"
    }
}
