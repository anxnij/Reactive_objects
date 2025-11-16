package com.example.a30prac

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a30prac.model.UiLog
import com.example.a30prac.ui.theme.AppTheme
import com.example.a30prac.viewmodel.ReactiveViewModel
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ReactiveDemoScreen()
                }
            }
        }
    }
}

@Composable
fun ReactiveDemoScreen(vm: ReactiveViewModel = viewModel()) {
    // 3) StateFlow (и 5) MutableStateFlow в VM): collectAsState() подписывает UI на StateFlow
    // vm.counterState — StateFlow<Int>, внутри VM он обновляется через MutableStateFlow
    val counter by vm.counterState.collectAsState()

    // 4) LiveData (и 5) MutableLiveData в VM): observeAsState() делает LiveData реактивной для Compose
    // vm.liveDataText — LiveData<String>, внутри VM пишем в MutableLiveData
    val liveDataMsg by vm.liveDataText.observeAsState("")

    // Доп. пример StateFlow: общий лог из VM
    val logs: List<UiLog> by vm.logsState.collectAsState()

    // 7) remember(): локальное состояние только в UI, не переживает пересоздание процесса
    var localClicks by remember { mutableIntStateOf(0) }

    // 2) SharedFlow: одноразовые события. Собираем их в UI через collectLatest в LaunchedEffect
    val sharedEvents = remember { mutableStateListOf<String>() }
    LaunchedEffect(Unit) {
        // vm.eventShared — SharedFlow<String>
        vm.eventShared.collectLatest { sharedEvents.add(0, it) }
    }

    // 6) Channel: сообщения через канал. В VM отправка в Channel, здесь собираем как flow
    val channelEvents = remember { mutableStateListOf<String>() }
    LaunchedEffect(Unit) {
        // vm.channelFlow — Flow<String>, “обертка” над receiveAsFlow() из Channel
        vm.channelFlow.collectLatest { channelEvents.add(0, it) }
    }

    // 1) Flow (cold): каждый новый сборщик запускает заново источник
    val plainFlowValues = remember { mutableStateListOf<Int>() }
    LaunchedEffect(Unit) {
        // simpleCountFlow() — холодный Flow<Int>, тут демонстрируем его эмиссии
        vm.simpleCountFlow().collectLatest { plainFlowValues.add(it) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Reactive Objects Demo",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        // 7) remember(): локальный счетчик, живет в композиции
        CardSection("remember() (Compose)") {
            Text("localClicks = $localClicks")
            Button(onClick = { localClicks++ }) { Text("remember++") }
        }

        // 3) StateFlow / 5) MutableStateFlow: читаем из StateFlow, изменяем через метод VM (который пишет в MutableStateFlow)
        CardSection("StateFlow / MutableStateFlow") {
            Text("counterState = $counter")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.incrementCounter() }) { Text("counter++") } // пишет в MutableStateFlow внутри VM
            }
        }

        // 2) SharedFlow: одноразовые события, без сохранения последнего значения
        CardSection("SharedFlow / MutableSharedFlow") {
            Button(onClick = { vm.fireOneTimeEvent() }) { Text("emit SharedFlow event") } // emit в MutableSharedFlow в VM
            Text("Last SharedFlow events:")
            MiniList(sharedEvents)
        }

        // 6) Channel: отправка сообщения в канал и чтение как flow
        CardSection("Channel") {
            Button(onClick = { vm.sendChannelMsg() }) { Text("send Channel msg") } // send в Channel в VM
            Text("Last Channel messages:")
            MiniList(channelEvents)
        }

        // 4) LiveData / 5) MutableLiveData: UI наблюдает LiveData, VM обновляет MutableLiveData
        CardSection("LiveData / MutableLiveData") {
            Text("liveDataMsg = $liveDataMsg")
            Button(onClick = { vm.updateLiveData() }) { Text("update LiveData") } // setValue/postValue в MutableLiveData в VM
        }

        // 1) Flow (cold): разовая демонстрация значений из холодного Flow
        CardSection("Flow (cold)") {
            Text("Values from simpleCountFlow():")
            MiniList(plainFlowValues.map { it.toString() })
        }

        // Просто сводный лог из VM (вероятно StateFlow), чтобы видно было все события
        CardSection("All logs (from ViewModel)") {
            LazyColumn(
                Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(logs) { log -> Text("${log.source}: ${log.message}") }
            }
        }
    }
}

@Composable
private fun CardSection(title: String, content: @Composable () -> Unit) {
    // Визуальный контейнер, тут логики реактивности нет — только UI
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun MiniList(items: List<String>) {
    // Компактный список последних значений из Flow/SharedFlow/Channel
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items.take(5).forEach { line -> Text("- $line") }
    }
}
