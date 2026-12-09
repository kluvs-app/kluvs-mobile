package com.ivangarzab.kluvs.storage

actual fun temporaryDirectory(): String = System.getProperty("java.io.tmpdir")!!
