package com.ivangarzab.kluvs.ui.components

import androidx.annotation.StringRes
import com.ivangarzab.kluvs.R
import com.ivangarzab.kluvs.model.Role

@StringRes
internal fun Role.labelRes(): Int = when (this) {
    Role.OWNER -> R.string.role_owner
    Role.ADMIN -> R.string.role_admin
    Role.MEMBER -> R.string.role_member
}
