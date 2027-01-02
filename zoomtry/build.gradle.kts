plugins { alias(libs.plugins.kotlin.multiplatform); alias(libs.plugins.compose.multiplatform); alias(libs.plugins.compose.compiler) }
kotlin { jvm(); sourceSets {
 commonMain { kotlin.srcDir("../shared/src/commonMain/kotlin") }
 commonMain.dependencies { implementation(libs.compose.runtime); implementation(libs.compose.foundation); implementation(libs.compose.material); implementation(libs.compose.ui); implementation(libs.navigationevent.compose); implementation(libs.compose.resources); implementation(libs.markdown.renderer); implementation(libs.markdown.renderer.m2); implementation(libs.coil.compose); implementation(libs.coil.svg); implementation(libs.coil.network.okhttp) }
 getByName("jvmMain") { kotlin.srcDir("jvmMain/kotlin") }
 getByName("jvmTest") { kotlin.srcDir("jvmTest/kotlin") }
 jvmTest.dependencies { implementation(compose.desktop.currentOs); implementation("org.jetbrains.compose.ui:ui-test-junit4:1.12.1"); implementation(kotlin("test-junit")) }
} }
compose.resources { packageOfResClass = "com.notebookplush.resources"; customDirectory("commonMain", provider { layout.projectDirectory.dir("../shared/src/commonMain/composeResources") }) }
tasks.withType<Test> { testLogging { showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }; ignoreFailures = false }
