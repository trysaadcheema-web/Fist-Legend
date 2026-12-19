package com.fistlegend.game.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.fistlegend.game.data.save.PlayerSave
import com.fistlegend.game.data.save.PlayerSaveRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PlayerProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PlayerSaveRepository(application)
    private val mutableProfile = MutableStateFlow(repository.load())
    val profile: StateFlow<PlayerSave> = mutableProfile.asStateFlow()

    fun update(save: PlayerSave) {
        mutableProfile.value = save
        repository.save(save)
    }
}
