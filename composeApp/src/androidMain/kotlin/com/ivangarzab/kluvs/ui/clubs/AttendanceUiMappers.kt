package com.ivangarzab.kluvs.ui.clubs

import com.ivangarzab.kluvs.clubs.presentation.AttendeeInfo
import com.ivangarzab.kluvs.designsystem.components.attendance.Attendee
import com.ivangarzab.kluvs.designsystem.components.controls.AttendanceOption
import com.ivangarzab.kluvs.model.AttendanceStatus

// UI mappers: presentation and domain types into the hollow attendance components (:designsystem
// sees no domain types). Not the data layer's mappers, which turn DTOs into domain models.

internal fun AttendanceStatus.toOption(): AttendanceOption = when (this) {
    AttendanceStatus.YES -> AttendanceOption.YES
    AttendanceStatus.NO -> AttendanceOption.NO
    AttendanceStatus.MAYBE -> AttendanceOption.MAYBE
}

internal fun AttendanceOption.toDomain(): AttendanceStatus = when (this) {
    AttendanceOption.YES -> AttendanceStatus.YES
    AttendanceOption.NO -> AttendanceStatus.NO
    AttendanceOption.MAYBE -> AttendanceStatus.MAYBE
}

internal fun AttendeeInfo.toAttendee(): Attendee =
    Attendee(id = memberId, name = name, handle = handle, avatarUrl = avatarUrl, option = status.toOption(), isOwn = isMe)
