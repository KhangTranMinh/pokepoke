package com.khangtm.pokepoke.buildlogic

import androidx.room.gradle.RoomExtension
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.findByType
import org.gradle.kotlin.dsl.getByType

class RoomConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("androidx.room")
        pluginManager.apply("com.google.devtools.ksp")

        extensions.getByType<RoomExtension>().schemaDirectory("$projectDir/schemas")

        // MigrationTestHelper reads the exported schemas from the test assets.
        extensions.findByType<LibraryExtension>()?.sourceSets?.getByName("test")?.assets?.directories?.add("$projectDir/schemas")

        addDep("implementation", "androidx-room-runtime")
        addDep("implementation", "androidx-room-ktx")
        addDep("ksp", "androidx-room-compiler")
        addDep("testImplementation", "androidx-room-testing")
    }
}
