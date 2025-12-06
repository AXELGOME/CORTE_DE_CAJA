package com.example.cortedecajaapp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class CajaViewModelFactory(private val repository: AppRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CajaViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CajaViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}