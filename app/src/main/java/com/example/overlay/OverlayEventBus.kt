package com.example.overlay

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface OverlayCommand {
    data object TriggerFaceIdSuccess : OverlayCommand
    data object TriggerFaceIdFail : OverlayCommand
    data object TriggerTouchId : OverlayCommand
}

object OverlayEventBus {
    private val _commands = MutableSharedFlow<OverlayCommand>(extraBufferCapacity = 8)
    val commands: SharedFlow<OverlayCommand> = _commands.asSharedFlow()

    fun emitFaceIdSuccess() {
        _commands.tryEmit(OverlayCommand.TriggerFaceIdSuccess)
    }

    fun emitFaceIdFail() {
        _commands.tryEmit(OverlayCommand.TriggerFaceIdFail)
    }

    fun emitTouchIdDemo() {
        _commands.tryEmit(OverlayCommand.TriggerTouchId)
    }
}
