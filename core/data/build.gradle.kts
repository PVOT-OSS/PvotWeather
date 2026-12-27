// SPDX-FileCopyrightText: 2026 Saalim Quadri <danascape@gmail.com>
// SPDX-License-Identifier: Apache-2.0

plugins {
    alias(libs.plugins.pvot.android.library)
    alias(libs.plugins.pvot.hilt)
    alias(libs.plugins.room)
    alias(libs.plugins.kotlin.serialization)
}

android { namespace = "org.prauga.weather.core.data" }

room { schemaDirectory("$projectDir/schemas") }

dependencies {
    api(project(":core:model"))
    api(project(":core:network"))
    api(libs.room.runtime)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    ksp(libs.room.compiler)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.client.mock)
}
