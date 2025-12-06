package com.example.cortedecajaapp

import android.app.Application

class CajaApplication : Application() {
    // Ya no necesitamos 'database' porque Firestore se maneja solo.
    // El repositorio nuevo tampoco pide parámetros en el paréntesis.
    val repository by lazy { AppRepository() }
}