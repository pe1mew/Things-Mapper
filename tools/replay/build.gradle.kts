// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

// A tool for developers, in no app package (REQ-C-015, TDS-9.4)

plugins {
    id("thingsmapper.jvm-tool")
}

application {
    applicationName = "thingsmapper-replay"
    mainClass = "nl.pe1mew.thingsmapper.replay.MainKt"
    // The MQTT library logs nothing here, and need not say so
    applicationDefaultJvmArgs = listOf("-Dslf4j.internal.verbosity=ERROR")
}

dependencies {
    implementation("nl.pe1mew.thingsmapper:core")
    implementation("nl.pe1mew.thingsmapper:net")
    // The format of a recording and the broker of the command `local`
    implementation("nl.pe1mew.thingsmapper:testing")
    implementation(libs.clikt)
    implementation(libs.hivemq.mqtt)
    // The track is read back by the module that it is made for (TC-RT-02)
    testImplementation("nl.pe1mew.thingsmapper:position-serial")
}
