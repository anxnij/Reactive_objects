package com.example.a30prac.viewmodel

import androidx.lifecycle.*
import com.example.a30prac.model.UiLog
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class ReactiveViewModel : ViewModel() {

    // 3) MutableStateFlow — изменяемое состояние (аналог LiveData, но реактивный)
    // хранит текущее значение счётчика, подписчики (StateFlow) сразу видят последнее состояние
    private val _counterState = MutableStateFlow(0)
    val counterState: StateFlow<Int> = _counterState.asStateFlow() // выдаём наружу как StateFlow (read-only)

    // 2) MutableSharedFlow — поток одноразовых событий, без сохранения последнего значения
    // используется для одноразовых сигналов (типа тостов, навигации)
    private val _eventShared = MutableSharedFlow<String>()
    val eventShared: SharedFlow<String> = _eventShared // наружу отдаём read-only SharedFlow

    // 4) MutableLiveData — старый, но удобный способ реактивных данных, наблюдаемый из UI
    // LiveData обновляется вручную (value / postValue)
    private val _liveDataText = MutableLiveData("LiveData initial value")
    val liveDataText: LiveData<String> = _liveDataText

    // 6) Channel — механизм отправки/приёма сообщений между корутинами (point-to-point)
    // Используем как очередь сообщений, превращаем в Flow для подписки в UI
    private val _channel = Channel<String>(Channel.BUFFERED)
    val channelFlow = _channel.receiveAsFlow() // получаем поток событий из канала

    // Вспомогательные логи — чтобы показать все события из разных источников
    private val _logsState = MutableStateFlow<List<UiLog>>(emptyList())
    val logsState: StateFlow<List<UiLog>> = _logsState.asStateFlow()

    private val _logsLiveData = MutableLiveData<List<UiLog>>(emptyList())
    val logsLiveData: LiveData<List<UiLog>> = _logsLiveData

    // 1) Flow (cold flow): каждый сборщик получает поток заново при подписке
    // Демонстрация "холодного" потока, который эмитит значения с задержкой
    fun simpleCountFlow() = flow {
        for (i in 1..5) {
            emit(i) // отправляем значение в поток
            delay(500) // имитация асинхронного обновления
        }
    }

    // 3) Работа со StateFlow: обновляем MutableStateFlow
    fun incrementCounter() {
        _counterState.update { it + 1 } // увеличиваем текущее значение
        appendLog("StateFlow", "counter = ${_counterState.value}")
    }

    // 2) SharedFlow: эмитим одноразовое событие (launch нужен, потому что emit — suspend)
    fun fireOneTimeEvent() {
        viewModelScope.launch {
            val msg = "SharedFlow event @${System.currentTimeMillis()}"
            _eventShared.emit(msg)
            appendLog("SharedFlow", msg)
        }
    }

    // 4) LiveData: обновляем значение в MutableLiveData
    fun updateLiveData() {
        val msg = "LiveData updated @${System.currentTimeMillis()}"
        _liveDataText.value = msg
        appendLog("LiveData", msg)
    }

    // 6) Channel: отправляем сообщение в канал (выполняется в корутине)
    fun sendChannelMsg() {
        val msg = "Channel msg @${System.currentTimeMillis()}"
        viewModelScope.launch { _channel.send(msg) } // передача через Channel
        appendLog("Channel", msg)
    }

    // Логируем все события из разных источников (Flow, SharedFlow, LiveData, Channel)
    private fun appendLog(source: String, msg: String) {
        val newItem = UiLog(source, msg)
        _logsState.update { it + newItem }        // обновляем StateFlow логов
        _logsLiveData.postValue(_logsState.value) // дублируем в LiveData (для примера)
    }
}
