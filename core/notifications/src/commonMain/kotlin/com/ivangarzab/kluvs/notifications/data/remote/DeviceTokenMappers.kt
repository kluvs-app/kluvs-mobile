package com.ivangarzab.kluvs.notifications.data.remote

import com.ivangarzab.kluvs.api.models.DeviceTokenRequestDto
import com.ivangarzab.kluvs.model.PushPlatform

/**
 * Maps a [PushPlatform] domain model to its device-token request payload counterpart.
 */
internal fun PushPlatform.toDto(): DeviceTokenRequestDto.Platform = when (this) {
    PushPlatform.ANDROID -> DeviceTokenRequestDto.Platform.android
    PushPlatform.IOS -> DeviceTokenRequestDto.Platform.ios
}
