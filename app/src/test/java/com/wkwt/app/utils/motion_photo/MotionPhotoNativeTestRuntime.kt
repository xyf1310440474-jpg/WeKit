package com.wkwt.app.utils.motion_photo

import java.io.File

/** Prepare with `cargo build -p wkwt-native --lib` before running parser integration tests. */
object MotionPhotoNativeTestRuntime {
    init {
        System.load(File("../target/debug/libwkwt_native.so").canonicalPath)
    }

    fun load() = Unit
}
