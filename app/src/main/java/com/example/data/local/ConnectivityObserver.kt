package com.example.data.local

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

class ConnectivityObserver(context: Context) {
  private val connectivityManager =
    context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

  val isOnline: Flow<Boolean> =
    callbackFlow {
        fun checkOnline(): Boolean {
          val cm = connectivityManager ?: return false
          return runCatching {
              val network = cm.activeNetwork ?: return@runCatching false
              val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
              caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }
            .getOrDefault(false)
        }

        trySend(checkOnline())

        val callback =
          object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
              trySend(true)
            }

            override fun onLost(network: Network) {
              trySend(checkOnline())
            }

            override fun onCapabilitiesChanged(
              network: Network,
              networkCapabilities: NetworkCapabilities,
            ) {
              trySend(
                networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
              )
            }
          }

        val request =
          NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        val registered =
          runCatching {
              connectivityManager?.registerNetworkCallback(request, callback)
              true
            }
            .getOrDefault(false)
        awaitClose {
          if (registered) {
            runCatching { connectivityManager?.unregisterNetworkCallback(callback) }
          }
        }
      }
      .distinctUntilChanged()
}
