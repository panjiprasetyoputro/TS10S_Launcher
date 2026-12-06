package com.panji.headunitlauncher.data.topway

enum class TopwaySlot(
    val id: String,
    val displayName: String,
    val defaultCandidates: List<CandidateTarget>,
) {
    RADIO(
        id = "radio",
        displayName = "Radio FM",
        defaultCandidates = listOf(
            CandidateTarget("com.tw.radio"),
            CandidateTarget("com.navradio.navradiopro"),
            CandidateTarget("com.navradio.navradiofree"),
            CandidateTarget("com.ts.radio"),
            CandidateTarget("com.ts.MainUI", "com.ts.main.radio.RadioMainActivity"),
            CandidateTarget("com.ts.MainUI", "com.ts.RadioActivity"),
            CandidateTarget("com.ts.MainUI"),
        ),
    ),
    BLUETOOTH(
        id = "bluetooth",
        displayName = "Bluetooth",
        defaultCandidates = listOf(
            CandidateTarget("com.tw.bt"),
            CandidateTarget("com.ts.bt"),
            CandidateTarget("com.ts.bluetooth"),
            CandidateTarget("com.ts.MainUI", "com.ts.bt.BtMusicActivity"),
            CandidateTarget("com.ts.MainUI", "com.ts.bt.BtConnectActivity"),
            CandidateTarget("com.ts.MainUI"),
        ),
    ),
    DSP_EQ(
        id = "dsp_eq",
        displayName = "DSP / EQ",
        defaultCandidates = listOf(
            CandidateTarget("com.tw.eq"),
            CandidateTarget("com.ts.sound"),
            CandidateTarget("com.ts.dsp"),
            CandidateTarget("com.ts.equalizer"),
            CandidateTarget("com.ts.MainUI", "com.ts.set.SetSoundActivity"),
            CandidateTarget("com.ts.MainUI"),
        ),
    ),
    ZLINK_CARPLAY(
        id = "zlink",
        displayName = "ZLink / CarPlay",
        defaultCandidates = listOf(
            CandidateTarget("com.zjinnova.zlink"),
            CandidateTarget("com.zjinnovations.zlink"),
            CandidateTarget("com.ts.zlink"),
            CandidateTarget("com.tlink"),
            CandidateTarget("com.tw.car"),
        ),
    ),
    CAMERA_360(
        id = "camera_360",
        displayName = "Kamera 360 / AVIN",
        defaultCandidates = listOf(
            CandidateTarget("com.tw.rightview"),
            CandidateTarget("com.tw.reverse"),
            CandidateTarget("com.tw.auxin"),
            CandidateTarget("com.ts.surround360"),
            CandidateTarget("com.ts.camera"),
            CandidateTarget("com.ts.dvr"),
            CandidateTarget("com.ts.carmera"),
            CandidateTarget("com.ts.MainUI"),
        ),
    ),
    NAVIGATION(
        id = "navigation",
        displayName = "Navigasi",
        defaultCandidates = listOf(
            CandidateTarget("com.google.android.apps.maps"),
            CandidateTarget("com.waze"),
            CandidateTarget("net.osmand"),
        ),
    );

    companion object {
        fun fromId(id: String): TopwaySlot? = entries.firstOrNull { it.id == id }
    }
}

data class CandidateTarget(
    val packageName: String,
    val activityClassName: String? = null,
)
