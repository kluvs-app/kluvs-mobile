package com.ivangarzab.kluvs.storage

import platform.Foundation.NSTemporaryDirectory

actual fun temporaryDirectory(): String = NSTemporaryDirectory().trimEnd('/')
