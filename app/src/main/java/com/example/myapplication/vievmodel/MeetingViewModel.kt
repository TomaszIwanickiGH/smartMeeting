package com.example.myapplication.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.Meeting
import com.example.myapplication.data.MeetingDao
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MeetingViewModel(private val dao: MeetingDao) : ViewModel() {

    val meetings: StateFlow<List<Meeting>> = dao.getAllMeetingsFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun addMeeting(meeting: Meeting) = viewModelScope.launch {
        dao.insert(meeting)
    }

    fun updateMeeting(meeting: Meeting) = viewModelScope.launch {
        dao.update(meeting)
    }

    fun deleteMeeting(meeting: Meeting) = viewModelScope.launch {
        dao.delete(meeting)
    }
}
