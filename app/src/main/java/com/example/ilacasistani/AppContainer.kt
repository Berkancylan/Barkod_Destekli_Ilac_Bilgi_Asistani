package com.example.ilacasistani

import android.content.Context
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ilacasistani.data.local.DeviceNetwork
import com.example.ilacasistani.data.local.IlacDatabase
import com.example.ilacasistani.data.local.ThemeStore
import com.example.ilacasistani.data.remote.ProspectusClient
import com.example.ilacasistani.data.repository.DrugRepositoryImpl
import com.example.ilacasistani.ui.IlacViewModel
import com.example.ilacasistani.vision.PhotoBarcodeScanner

class AppContainer(private val app: Context) {
    private val dispatchers = AppDispatchers()
    private val database = IlacDatabase.open(app)

    // Ekran döndüğünde Android mevcut ViewModel'i kullanıyor, bağımlılıkları tekrar kurmuyoruz.
    val factory = viewModelFactory {
        initializer {
            IlacViewModel(
                repository = DrugRepositoryImpl(
                    ProspectusClient,
                    database.drugDao(),
                    dispatchers,
                    DeviceNetwork(app)
                ),
                scanner = PhotoBarcodeScanner(app, dispatchers),
                themes = ThemeStore(app, dispatchers.io)
            )
        }
    }
}
