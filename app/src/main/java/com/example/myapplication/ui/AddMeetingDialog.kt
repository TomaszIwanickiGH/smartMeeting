package com.example.myapplication.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.Meeting
import java.util.*

@Composable
fun AddMeetingDialog(
    onDismiss: () -> Unit,
    onAdd: (Meeting) -> Unit,
    initialMeeting: Meeting? = null
) {
    var title by remember { mutableStateOf(initialMeeting?.title ?: "") }

    // --- poprawiona obsługa daty ---
    val calendar = Calendar.getInstance().apply {
        timeZone = TimeZone.getDefault()
    }

    var selectedTime by remember {
        mutableStateOf(initialMeeting?.startTime ?: calendar.timeInMillis)
    }

    // Po wybraniu daty i czasu aktualizujemy calendar na podstawie selectedTime
    calendar.timeInMillis = selectedTime

    var durationText by remember { mutableStateOf("1") }  // <- poprawione, nic nie nadpisuje automatycznie

    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dodaj spotkanie") },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nazwa spotkania") }
                )

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(onClick = {
                    val now = Calendar.getInstance()

                    // Wybór daty
                    DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            calendar.set(Calendar.YEAR, year)
                            calendar.set(Calendar.MONTH, month)
                            calendar.set(Calendar.DAY_OF_MONTH, day)

                            // Wybór godziny
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    calendar.set(Calendar.HOUR_OF_DAY, hour)
                                    calendar.set(Calendar.MINUTE, minute)
                                    calendar.set(Calendar.SECOND, 0)

                                    // Ustawienie nowej daty
                                    selectedTime = calendar.timeInMillis
                                },
                                calendar.get(Calendar.HOUR_OF_DAY),
                                calendar.get(Calendar.MINUTE),
                                true
                            ).show()
                        },
                        calendar.get(Calendar.YEAR),
                        calendar.get(Calendar.MONTH),
                        calendar.get(Calendar.DAY_OF_MONTH)
                    ).apply {
                        // 🔒 BLOKADA dat przeszłych
                        datePicker.minDate = now.timeInMillis
                    }.show()
                }) {
                    Text("Wybierz datę i godzinę rozpoczęcia")
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = durationText,
                    onValueChange = { input ->
                        durationText = input.filter { it.isDigit() }  // tylko cyfry
                        if (durationText.isEmpty()) durationText = ""  // pozwalamy usunąć wszystko
                    },
                    label = { Text("Czas trwania (minuty)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val durationMinutes = durationText.toIntOrNull()
                val now = System.currentTimeMillis()

                when {
                    title.isBlank() ->
                        Toast.makeText(context, "Podaj nazwę spotkania", Toast.LENGTH_SHORT).show()

                    selectedTime < now ->
                        Toast.makeText(context, "Spotkanie nie może być w przeszłości", Toast.LENGTH_SHORT).show()

                    durationMinutes == null || durationMinutes < 1 ->
                        Toast.makeText(context, "Czas trwania musi być liczbą > 0", Toast.LENGTH_SHORT).show()

                    else -> {
                        val endTime = selectedTime + durationMinutes * 60_000L
                        onAdd(Meeting(title = title, startTime = selectedTime, endTime = endTime))
                        onDismiss()
                    }
                }
            }) {
                Text("Dodaj")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Anuluj") }
        }
    )
}
