package com.example.myapplication.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.Meeting
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    meetings: List<Meeting>,
    onAddMeeting: (Meeting) -> Unit,
    onUpdateMeeting: (Meeting) -> Unit,
    onDeleteMeeting: (Meeting) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var meetingToEdit by remember { mutableStateOf<Meeting?>(null) }

    Column(modifier = Modifier.padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Twoje spotkania", style = MaterialTheme.typography.titleLarge)
            Button(onClick = {
                meetingToEdit = null
                showDialog = true
            }) {
                Text("Dodaj spotkanie")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(modifier = Modifier.fillMaxWidth()) {
            items(meetings.sortedByDescending { it.startTime }) { meeting ->
                MeetingItem(
                    meeting = meeting,
                    onDelete = { onDeleteMeeting(meeting) },
                    onEdit = {
                        meetingToEdit = meeting
                        showDialog = true
                    }
                )
            }
        }
    }

    if (showDialog) {
        AddOrEditMeetingDialog(
            initialMeeting = meetingToEdit,
            onDismiss = {
                showDialog = false
                meetingToEdit = null
            },
            onSave = { meeting ->
                if (meetingToEdit != null) {
                    onUpdateMeeting(meeting)
                } else {
                    onAddMeeting(meeting)
                }
                showDialog = false
                meetingToEdit = null
            }
        )
    }
}

@Composable
fun MeetingItem(
    meeting: Meeting,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clickable { onEdit() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("📌 ${meeting.title}", style = MaterialTheme.typography.titleMedium)
                Text("Start: ${sdf.format(Date(meeting.startTime))}")
                Text("Koniec: ${sdf.format(Date(meeting.endTime))}")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Usuń")
            }
        }
    }
}

@Composable
fun AddOrEditMeetingDialog(
    initialMeeting: Meeting? = null,
    onDismiss: () -> Unit,
    onSave: (Meeting) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initialMeeting?.title ?: "") }
    var durationMinutes by remember { mutableStateOf(
        initialMeeting?.let { ((it.endTime - it.startTime)/60000).toString() } ?: "30"
    ) }
    var selectedDate by remember { mutableStateOf(
        initialMeeting?.let { Calendar.getInstance().apply { timeInMillis = it.startTime } } ?: Calendar.getInstance()
    ) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val isEdit = initialMeeting != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edytuj spotkanie" else "Dodaj spotkanie") },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Tytuł spotkania*") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = durationMinutes,
                    onValueChange = { durationMinutes = it.filter { c -> c.isDigit() } },
                    label = { Text("Czas trwania (min)") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                Button(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Wybierz datę: ${selectedDate.get(Calendar.DAY_OF_MONTH)}/" +
                            "${selectedDate.get(Calendar.MONTH)+1}/${selectedDate.get(Calendar.YEAR)}")
                }

                Spacer(Modifier.height(4.dp))

                Button(onClick = { showTimePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Wybierz godzinę: ${selectedDate.get(Calendar.HOUR_OF_DAY)}:" +
                            "${selectedDate.get(Calendar.MINUTE).toString().padStart(2,'0')}")
                }

                if (showDatePicker) {
                    DatePickerDialog(
                        context,
                        { _, year, month, dayOfMonth ->
                            selectedDate.set(Calendar.YEAR, year)
                            selectedDate.set(Calendar.MONTH, month)
                            selectedDate.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                            showDatePicker = false
                        },
                        selectedDate.get(Calendar.YEAR),
                        selectedDate.get(Calendar.MONTH),
                        selectedDate.get(Calendar.DAY_OF_MONTH)
                    ).apply {
                        datePicker.minDate = System.currentTimeMillis()
                    }.show()
                }

                if (showTimePicker) {
                    val now = Calendar.getInstance()

                    TimePickerDialog(
                        context,
                        { _, hour, minute ->
                            val temp = selectedDate.clone() as Calendar
                            temp.set(Calendar.HOUR_OF_DAY, hour)
                            temp.set(Calendar.MINUTE, minute)
                            temp.set(Calendar.SECOND, 0)
                            temp.set(Calendar.MILLISECOND, 0)

                            val isSameDay =
                                temp.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
                                        temp.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)

                            if (isSameDay && temp.before(now)) {
                                Toast.makeText(
                                    context,
                                    "Nie można wybrać przeszłej godziny",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                selectedDate.timeInMillis = temp.timeInMillis
                                showTimePicker = false
                            }
                        },
                        selectedDate.get(Calendar.HOUR_OF_DAY),
                        selectedDate.get(Calendar.MINUTE),
                        true
                    ).show()
                }

            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isBlank()) {
                    Toast.makeText(context,"Tytuł jest wymagany",Toast.LENGTH_SHORT).show()
                    return@Button
                }

                val start = selectedDate.timeInMillis
                val duration = durationMinutes.toLongOrNull() ?: 30
                val end = start + duration*60_000

                val meeting = Meeting(
                    id = initialMeeting?.id,
                    title = title,
                    startTime = start,
                    endTime = end
                )
                onSave(meeting)
            }) {
                Text(if (isEdit) "Zapisz zmiany" else "Dodaj spotkanie")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anuluj")
            }
        }
    )
}
