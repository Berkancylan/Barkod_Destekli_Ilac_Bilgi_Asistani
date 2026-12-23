package com.example.ilacasistani.data.local

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

fun interface NetworkStatus {
    // Cihazın interneti var mı.
    fun online(): Boolean
}

class DeviceNetwork(context: Context) : NetworkStatus {
    private val manager = context.getSystemService(ConnectivityManager::class.java)

    // İstek atmadan önce cihazın ağa bağlı olup olmadığına bakar.
    override fun online(): Boolean {
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
