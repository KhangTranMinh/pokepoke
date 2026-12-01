package com.khangtm.pokepoke.debugtool

/** Loading state of one piece of data on a debug screen. */
internal sealed interface DebugLoad<out T> {
    data object Loading : DebugLoad<Nothing>
    data class Loaded<T>(val value: T) : DebugLoad<T>
    data class Failed(val message: String) : DebugLoad<Nothing>
}
