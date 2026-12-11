package pl.septicwolf818.calltamer.ui.addblock

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.text.util.LocalePreferences
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.septicwolf818.calltamer.R
import pl.septicwolf818.calltamer.data.model.BlockBehavior
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DurationSelectionScreen(
    phoneNumber: String,
    existingRuleId: Long? = null,
    onBlockCreated: () -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: DurationSelectionViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(phoneNumber) {
        viewModel.setPhoneNumber(phoneNumber)
    }

    LaunchedEffect(existingRuleId) {
        if (existingRuleId != null) {
            viewModel.setExistingRule(existingRuleId)
        }
    }

    LaunchedEffect(state.saved) {
        if (state.saved) {
            Toast.makeText(
                context,
                context.resources.getString(R.string.duration_success),
                Toast.LENGTH_SHORT
            ).show()
            onBlockCreated()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (existingRuleId != null) R.string.title_change_duration
                            else R.string.title_set_duration
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.nav_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.duration_block_label, phoneNumber),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        stringResource(R.string.duration_behavior_label),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.selectedBehavior == BlockBehavior.REJECT,
                            onClick = { viewModel.setBehavior(BlockBehavior.REJECT) },
                            label = { Text(stringResource(R.string.duration_reject)) }
                        )
                        FilterChip(
                            selected = state.selectedBehavior == BlockBehavior.SILENCE,
                            onClick = { viewModel.setBehavior(BlockBehavior.SILENCE) },
                            label = { Text(stringResource(R.string.duration_silence)) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        stringResource(R.string.duration_label),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.selectedDuration == DurationChoice.TEMP_60,
                            onClick = { viewModel.selectDuration(DurationChoice.TEMP_60) },
                            label = { Text(stringResource(R.string.duration_1h)) }
                        )
                        FilterChip(
                            selected = state.selectedDuration == DurationChoice.TEMP_120,
                            onClick = { viewModel.selectDuration(DurationChoice.TEMP_120) },
                            label = { Text(stringResource(R.string.duration_2h)) }
                        )
                        FilterChip(
                            selected = state.selectedDuration == DurationChoice.TEMP_480,
                            onClick = { viewModel.selectDuration(DurationChoice.TEMP_480) },
                            label = { Text(stringResource(R.string.duration_8h)) }
                        )
                        FilterChip(
                            selected = state.selectedDuration == DurationChoice.UNTIL_TOMORROW,
                            onClick = { viewModel.selectDuration(DurationChoice.UNTIL_TOMORROW) },
                            label = { Text(stringResource(R.string.duration_until_tomorrow)) }
                        )
                        FilterChip(
                            selected = state.selectedDuration == DurationChoice.CUSTOM,
                            onClick = { showDatePicker = true },
                            label = { Text(stringResource(R.string.duration_custom)) }
                        )
                        FilterChip(
                            selected = state.selectedDuration == DurationChoice.PERMANENT,
                            onClick = { viewModel.selectDuration(DurationChoice.PERMANENT) },
                            label = { Text(stringResource(R.string.duration_permanent)) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (state.isSaving) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.padding(end = 12.dp))
                        Text(
                            stringResource(R.string.duration_saving),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Button(
                enabled = state.selectedDuration != null && !state.isSaving,
                onClick = { viewModel.createBlock() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    stringResource(R.string.duration_create),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        if (showDatePicker) {
            CustomDateTimePicker(
                onConfirm = { millis ->
                    viewModel.selectCustomDate(millis)
                    showDatePicker = false
                },
                onDismiss = { showDatePicker = false }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomDateTimePicker(
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState()
    var selectedDateMillis by remember { mutableStateOf<Long?>(null) }

    if (selectedDateMillis == null) {
        DatePickerDialog(
            onDismissRequest = onDismiss,
            confirmButton = {
                TextButton(onClick = {
                    selectedDateMillis = datePickerState.selectedDateMillis
                }) {
                    Text(stringResource(R.string.duration_next))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.duration_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    } else {
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        var hour24 by remember { mutableIntStateOf(now.hour) }
        var minute by remember { mutableIntStateOf(now.minute) }
        val hourCycle = LocalePreferences.getHourCycle(Locale.getDefault())
        val use12Hour =
            hourCycle == LocalePreferences.HourCycle.H11 ||
                hourCycle == LocalePreferences.HourCycle.H12

        val hourDisplay = if (use12Hour) {
            val display12 = if (hour24 % 12 == 0) 12 else hour24 % 12
            String.format(Locale.getDefault(), "%d", display12)
        } else {
            String.format(Locale.getDefault(), "%02d", hour24)
        }
        val minuteDisplay = String.format(Locale.getDefault(), "%02d", minute)
        val period = if (use12Hour) if (hour24 < 12) "AM" else "PM" else ""

        androidx.compose.material3.AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.duration_time_label)) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                        TimeValueColumn(
                            value = hourDisplay,
                            upDescription = stringResource(R.string.duration_hour_up),
                            downDescription = stringResource(R.string.duration_hour_down),
                            onUp = { hour24 = (hour24 + 1) % 24 },
                            onDown = { hour24 = (hour24 - 1 + 24) % 24 },
                            suffix = period
                        )
                        TimeValueColumn(
                            value = minuteDisplay,
                            upDescription = stringResource(R.string.duration_minute_up),
                            downDescription = stringResource(R.string.duration_minute_down),
                            onUp = { minute = (minute + 1) % 60 },
                            onDown = { minute = (minute - 1 + 60) % 60 }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val localDate = Instant.ofEpochMilli(selectedDateMillis!!)
                            .atZone(zone)
                            .toLocalDate()
                        val combined = localDate
                            .atTime(hour24, minute)
                            .atZone(zone)
                            .toInstant()
                            .toEpochMilli()
                        onConfirm(combined)
                    }
                ) {
                    Text(stringResource(R.string.duration_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedDateMillis = null }) {
                    Text(stringResource(R.string.duration_back))
                }
            }
        )
    }
}

@Composable
private fun TimeValueColumn(
    value: String,
    upDescription: String,
    downDescription: String,
    onUp: () -> Unit,
    onDown: () -> Unit,
    suffix: String = ""
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onUp) {
            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = upDescription)
        }
        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Text(value, style = MaterialTheme.typography.headlineMedium)
            if (suffix.isNotEmpty()) Text(suffix)
        }
        IconButton(onClick = onDown) {
            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = downDescription)
        }
    }
}
