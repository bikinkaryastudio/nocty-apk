package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.LocalNoctyStrings
import com.example.i18n.NoctyLanguage
import com.example.ui.components.IosInsetGroupedContainer
import com.example.ui.components.IosSectionHeader
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NoctyTheme

private data class OpenSourceLibraryNotice(
    val name: String,
    val groupArtifact: String,
    val copyrightHolder: String,
    val licenseName: String,
    val licenseBadgeColor: Color
)

private val APACHE_2_COLOR = Color(0xFF34C759)
private val MIT_COLOR = Color(0xFF40C8FF)
private val GOOGLE_SDK_COLOR = Color(0xFFA78BFA)

private val NOCTY_OPEN_SOURCE_LIBRARIES = listOf(
    OpenSourceLibraryNotice(
        name = "AndroidX & Jetpack Core",
        groupArtifact = "androidx.core / activity / browser / datastore / lifecycle / navigation / palette / room",
        copyrightHolder = "The Android Open Source Project",
        licenseName = "Apache-2.0",
        licenseBadgeColor = APACHE_2_COLOR
    ),
    OpenSourceLibraryNotice(
        name = "Jetpack Compose & Material 3",
        groupArtifact = "androidx.compose.ui / material3 / material-icons",
        copyrightHolder = "The Android Open Source Project",
        licenseName = "Apache-2.0",
        licenseBadgeColor = APACHE_2_COLOR
    ),
    OpenSourceLibraryNotice(
        name = "AndroidX Media3 (ExoPlayer & Session)",
        groupArtifact = "androidx.media3:media3-exoplayer / media3-session / media3-common",
        copyrightHolder = "The Android Open Source Project",
        licenseName = "Apache-2.0",
        licenseBadgeColor = APACHE_2_COLOR
    ),
    OpenSourceLibraryNotice(
        name = "Coil 3 Image Loading",
        groupArtifact = "io.coil-kt.coil3:coil-compose / coil-network-okhttp",
        copyrightHolder = "Coil Contributors",
        licenseName = "Apache-2.0",
        licenseBadgeColor = APACHE_2_COLOR
    ),
    OpenSourceLibraryNotice(
        name = "Haze Liquid Glass Blur",
        groupArtifact = "dev.chrisbanes.haze:haze",
        copyrightHolder = "Chris Banes",
        licenseName = "Apache-2.0",
        licenseBadgeColor = APACHE_2_COLOR
    ),
    OpenSourceLibraryNotice(
        name = "OkHttp & Retrofit",
        groupArtifact = "com.squareup.okhttp3:okhttp & com.squareup.retrofit2:retrofit",
        copyrightHolder = "Square, Inc.",
        licenseName = "Apache-2.0",
        licenseBadgeColor = APACHE_2_COLOR
    ),
    OpenSourceLibraryNotice(
        name = "Kotlin Coroutines, Serialization & Ktor",
        groupArtifact = "org.jetbrains.kotlinx & io.ktor:ktor-client-android",
        copyrightHolder = "JetBrains s.r.o.",
        licenseName = "Apache-2.0",
        licenseBadgeColor = APACHE_2_COLOR
    ),
    OpenSourceLibraryNotice(
        name = "Supabase Kotlin SDK",
        groupArtifact = "io.github.jan-tennert.supabase:auth-kt / postgrest-kt / storage-kt",
        copyrightHolder = "Jan Tennert & Supabase Community",
        licenseName = "MIT",
        licenseBadgeColor = MIT_COLOR
    ),
    OpenSourceLibraryNotice(
        name = "Vanniktech Emoji iOS",
        groupArtifact = "com.vanniktech:emoji-ios",
        copyrightHolder = "Niklas Baudy (Vanniktech)",
        licenseName = "Apache-2.0",
        licenseBadgeColor = APACHE_2_COLOR
    ),
    OpenSourceLibraryNotice(
        name = "Google ML Kit Subject Segmentation",
        groupArtifact = "com.google.android.gms:play-services-mlkit-subject-segmentation",
        copyrightHolder = "Google LLC",
        licenseName = "Google APIs / Play Services SDK",
        licenseBadgeColor = GOOGLE_SDK_COLOR
    )
)

@Composable
internal fun OpenSourceLicensesSubPage() {
    val isIndo = LocalNoctyStrings.current.language == NoctyLanguage.INDONESIAN
    val colors = NoctyTheme.colors
    var expandedLicenseKey by remember { mutableStateOf<String?>("apache") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("open_source_licenses_page"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            IosSectionHeader(if (isIndo) "Kepatuhan Lisensi" else "License Compliance")
            IosInsetGroupedContainer {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = APACHE_2_COLOR,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (isIndo) "100% Pustaka Permisif & SDK Resmi" else "100% Permissive & Official SDKs",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (isIndo) {
                                "NOCTY tidak menggunakan pustaka GPL-2.0, GPL-3.0, atau AGPL (seperti NewPipeExtractor). Semua fitur jaringan & audio berjalan di atas OkHttp dan AndroidX Media3."
                            } else {
                                "NOCTY contains zero GPL-2.0, GPL-3.0, or AGPL dependencies. All networking and audio playback run natively on OkHttp and AndroidX Media3."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }

        item {
            IosSectionHeader(if (isIndo) "Pustaka Pihak Ketiga" else "Third-Party Libraries")
            IosInsetGroupedContainer {
                NOCTY_OPEN_SOURCE_LIBRARIES.forEachIndexed { idx, lib ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = lib.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${lib.copyrightHolder} • ${lib.groupArtifact}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = lib.licenseBadgeColor.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = lib.licenseName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = lib.licenseBadgeColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (idx != NOCTY_OPEN_SOURCE_LIBRARIES.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = colors.glassBorderMid.copy(alpha = 0.50f),
                                modifier = Modifier.padding(start = 16.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            IosSectionHeader(if (isIndo) "Teks Lisensi Resmi" else "Official License Texts")
            IosInsetGroupedContainer {
                ExpandableLicenseTextRow(
                    title = "Apache License, Version 2.0",
                    subtitle = "AndroidX, Jetpack Compose, Media3, Coil, Haze, OkHttp, Retrofit, Ktor, Kotlinx, Vanniktech",
                    expanded = expandedLicenseKey == "apache",
                    licenseBody = APACHE_2_0_LICENSE_TEXT,
                    showDivider = true,
                    testTag = "license_expand_apache2",
                    onToggle = {
                        expandedLicenseKey = if (expandedLicenseKey == "apache") null else "apache"
                    }
                )
                ExpandableLicenseTextRow(
                    title = "The MIT License (MIT)",
                    subtitle = "Supabase Kotlin SDK & Robolectric",
                    expanded = expandedLicenseKey == "mit",
                    licenseBody = MIT_LICENSE_TEXT,
                    showDivider = true,
                    testTag = "license_expand_mit",
                    onToggle = {
                        expandedLicenseKey = if (expandedLicenseKey == "mit") null else "mit"
                    }
                )
                ExpandableLicenseTextRow(
                    title = "Google APIs / ML Kit SDK & Desugaring Notice",
                    subtitle = "Google ML Kit Subject Segmentation & Android coreLibraryDesugaring (Classpath Exception)",
                    expanded = expandedLicenseKey == "google",
                    licenseBody = GOOGLE_AND_DESUGAR_NOTICE,
                    showDivider = false,
                    testTag = "license_expand_google",
                    onToggle = {
                        expandedLicenseKey = if (expandedLicenseKey == "google") null else "google"
                    }
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ExpandableLicenseTextRow(
    title: String,
    subtitle: String,
    expanded: Boolean,
    licenseBody: String,
    showDivider: Boolean,
    testTag: String,
    onToggle: () -> Unit
) {
    val colors = NoctyTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Description,
                contentDescription = null,
                tint = colors.textPrimary.copy(alpha = 0.88f),
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = colors.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
        AnimatedVisibility(visible = expanded) {
            Text(
                text = licenseBody,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                ),
                color = colors.textSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
            )
        }
        if (showDivider) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = colors.glassBorderMid.copy(alpha = 0.50f),
                modifier = Modifier.padding(start = 48.dp)
            )
        }
    }
}

private const val APACHE_2_0_LICENSE_TEXT = """Apache License
Version 2.0, January 2004
http://www.apache.org/licenses/

TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION

1. Definitions.
"License" shall mean the terms and conditions for use, reproduction, and distribution as defined by Sections 1 through 9 of this document.
"Licensor" shall mean the copyright owner or entity authorized by the copyright owner that is granting the License.
"Legal Entity" shall mean the union of the acting entity and all other entities that control, are controlled by, or are under common control with that entity.
"You" (or "Your") shall mean an individual or Legal Entity exercising permissions granted by this License.
"Source" form shall mean the preferred form for making modifications, including but not limited to software source code, documentation source, and configuration files.
"Object" form shall mean any form resulting from mechanical transformation or translation of a Source form, including but not limited to compiled object code, generated documentation, and conversions to other media types.
"Work" shall mean the work of authorship made available under the License.
"Derivative Works" shall mean any work, whether in Source or Object form, that is based on (or derived from) the Work.
"Contribution" shall mean any work of authorship intentionally submitted to the Licensor for inclusion in the Work.
"Contributor" shall mean Licensor and any individual or Legal Entity on behalf of whom a Contribution has been received by Licensor.

2. Grant of Copyright License. Subject to the terms and conditions of this License, each Contributor hereby grants to You a perpetual, worldwide, non-exclusive, no-charge, royalty-free, irrevocable copyright license to reproduce, prepare Derivative Works of, publicly display, publicly perform, sublicense, and distribute the Work and such Derivative Works in Source or Object form.

3. Grant of Patent License. Subject to the terms and conditions of this License, each Contributor hereby grants to You a perpetual, worldwide, non-exclusive, no-charge, royalty-free, irrevocable patent license to make, have made, use, offer to sell, sell, import, and otherwise transfer the Work.

4. Redistribution. You may reproduce and distribute copies of the Work or Derivative Works thereof in any medium, with or without modifications, and in Source or Object form, provided that You meet the following conditions:
(a) You must give any other recipients of the Work or Derivative Works a copy of this License; and
(b) You must cause any modified files to carry prominent notices stating that You changed the files; and
(c) You must retain, in the Source form of any Derivative Works that You distribute, all copyright, patent, trademark, and attribution notices from the Source form of the Work; and
(d) If the Work includes a "NOTICE" text file as part of its distribution, then any Derivative Works that You distribute must include a readable copy of the attribution notices contained within such NOTICE file.

7. Disclaimer of Warranty. Unless required by applicable law or agreed to in writing, Licensor provides the Work on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.

8. Limitation of Liability. In no event and under no legal theory, whether in tort (including negligence), contract, or otherwise, unless required by applicable law, shall any Contributor be liable to You for damages."""

private const val MIT_LICENSE_TEXT = """MIT License

Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE."""

private const val GOOGLE_AND_DESUGAR_NOTICE = """Google ML Kit Subject Segmentation (play-services-mlkit-subject-segmentation) is licensed under the Google APIs Terms of Service and Android Software Development Kit License Agreement.

Android Gradle Plugin Core Library Desugaring (com.android.tools:desugar_jdk_libs) is standard Android toolchain support code distributed under GPL-2.0 WITH Classpath-exception-2.0, which explicitly permits linking with independent modules under permissive or proprietary terms without copyleft propagation."""
