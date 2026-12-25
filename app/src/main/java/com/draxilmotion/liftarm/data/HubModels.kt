package com.draxilmotion.liftarm.data

import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.tools.PartRenders

data class LegoHub(
    val name: String,
    val partNum: String?,
    val family: String,
    val power: String,
    val volts: Double,
    val outputs: Int,
    val bluetooth: Boolean,
    val imageRes: Int?,
    val year: Int,
    val noteRes: Int? = null
)

val standardHubs = listOf(
    LegoHub("Technic Hub (88012)", "85824", "Powered Up", "6 × AA", 9.0, 4, true, R.drawable.render_hub_technic_hub, 2019),
    LegoHub("Powered Up Hub (88009)", "28738", "Powered Up", "6 × AAA", 9.0, 2, true, R.drawable.render_hub_pu_hub, 2018),
    LegoHub("Move Hub (88006)", "bb0894c01", "Powered Up", "6 × AAA", 9.0, 2, true, R.drawable.hub_move, 2017),
    LegoHub("SPIKE Prime Hub (45601)", "53444c01", "SPIKE", "Li-ion 2100 mAh", 7.3, 6, true, R.drawable.hub_prime, 2019),
    LegoHub("Robot Inventor Hub (51515)", "67718c01", "MINDSTORMS", "Li-ion 2100 mAh", 7.3, 6, true, R.drawable.hub_inventor, 2020),
    LegoHub("SPIKE Essential Hub (45609)", "67351c01", "SPIKE", "Li-ion 600 mAh", 3.7, 2, true, R.drawable.hub_essential, 2021),
    LegoHub("Powered Up Battery Box, 2-port", "85825", "Powered Up", "6 × AA", 9.0, 2, false, R.drawable.render_hub_pu_battery_box, 2020),
    LegoHub("Power Functions Battery Box (8881)", "16511", "Power Functions", "6 × AA", 9.0, 1, false, R.drawable.render_hub_pf_8881, 2007),
    LegoHub("Power Functions AAA Battery Box (88000)", "64228", "Power Functions", "6 × AAA", 9.0, 1, false, R.drawable.render_hub_pf_aaa, 2011),
    LegoHub("Power Functions Rechargeable Battery (8878)", "84599", "Power Functions", "Li-Po 1100 mAh", 7.4, 1, false, R.drawable.render_hub_pf_lipo, 2009),
    LegoHub("Technic 9V Battery Box with Beams", "54734", "9V", "6 × AA", 9.0, 1, false, R.drawable.render_hub_technic_9v_beams, 2006),
    LegoHub("9V Battery Box 4 × 14 × 4", "2847", "9V", "6 × AA", 9.0, 1, false, R.drawable.render_hub_9v_yellow, 1990),
    LegoHub("4.5V Stick Battery Box 4 × 24", "4350", "4.5V", "3 × C", 4.5, 1, false, R.drawable.render_hub_4_5v_stick, 1982),
    LegoHub("4.5V Battery Box 6 × 11", "468", "4.5V", "3 batteries", 4.5, 1, false, R.drawable.render_hub_4_5v_box, 1966),
    LegoHub("EV3 Intelligent Brick (45500)", "95646c01", "MINDSTORMS", "6 × AA", 9.0, 4, true, R.drawable.render_hub_ev3, 2013),
    LegoHub("NXT Intelligent Brick (9841)", "53788", "MINDSTORMS", "6 × AA", 9.0, 3, true, R.drawable.render_hub_nxt, 2006),
    LegoHub("WeDo 2.0 Smarthub (45301)", "19071c01", "WeDo 2.0", "2 × AA", 3.0, 2, true, R.drawable.render_hub_wedo2, 2016),
    LegoHub("RCX 1.0", "884a", "MINDSTORMS", "6 × AA", 9.0, 3, false, R.drawable.render_hub_rcx, 1998),
    LegoHub("Scout", "32104c01", "MINDSTORMS", "6 × AA", 9.0, 2, false, R.drawable.render_hub_scout, 1999),
    LegoHub("Code Pilot", "32021c01", "Technic", "6 × AA", 9.0, 1, false, R.drawable.render_hub_code_pilot, 1997),
    LegoHub("CyberMaster (8482)", null, "Technic", "6 × AA", 9.0, 1, false, PartRenders.named["render_hub_cybermaster"], 1998, R.string.hub_note_cybermaster),
    LegoHub("Micro Scout (9748)", "32344", "MINDSTORMS", "1 × 9V", 9.0, 0, false, PartRenders.named["render_hub_micro_scout"], 1999, R.string.hub_note_micro_scout),
    LegoHub("Spybotics Module", "4232c01", "Spybotics", "3 × AA", 4.5, 0, false, PartRenders.named["render_hub_spybotics"], 2002, R.string.hub_note_spybotics),
    LegoHub("WeDo USB Hub (9581)", null, "WeDo", "USB", 5.0, 2, false, PartRenders.named["render_hub_wedo1"], 2009, R.string.hub_note_wedo1)
)

enum class ControlKind(val label: Int) {
    REMOTE(R.string.controls_kind_remote),
    RECEIVER(R.string.controls_kind_receiver),
    REGULATOR(R.string.controls_kind_regulator),
    SWITCH(R.string.controls_kind_switch)
}

enum class ControlLink(val label: Int) {
    IR(R.string.controls_link_ir),
    BLUETOOTH(R.string.hubs_bluetooth),
    RADIO(R.string.controls_link_radio),
    CABLE(R.string.controls_link_wire)
}

data class LegoControl(
    val name: String,
    val partNum: String,
    val family: String,
    val kind: ControlKind,
    val link: ControlLink,
    val channels: Int?,
    val batteries: String?,
    val powerRes: Int?,
    val imageName: String,
    val year: Int
)

val standardControls = listOf(
    LegoControl("Power Functions IR Remote Control (8885)", "58122c01", "Power Functions", ControlKind.REMOTE, ControlLink.IR, 4, "3 × AAA", null, "render_hub_pf_ir_remote", 2007),
    LegoControl("Power Functions IR Speed Remote Control (8879)", "64227c01", "Power Functions", ControlKind.REMOTE, ControlLink.IR, 4, "3 × AAA", null, "render_hub_pf_speed_remote", 2009),
    LegoControl("Power Functions IR Receiver (8884)", "58123c01", "Power Functions", ControlKind.RECEIVER, ControlLink.IR, 4, null, R.string.controls_power_box, "render_hub_pf_ir_receiver", 2007),
    LegoControl("Power Functions Control Switch (8869)", "bb0339c01", "Power Functions", ControlKind.SWITCH, ControlLink.CABLE, null, null, R.string.controls_power_box, "render_hub_pf_switch", 2009),
    LegoControl("Powered Up Remote Control (88010)", "28739c01", "Powered Up", ControlKind.REMOTE, ControlLink.BLUETOOTH, null, "4 × AAA", null, "render_hub_pu_remote", 2018),
    LegoControl("9V Train Speed Regulator (4548)", "2868b", "9V", ControlKind.REGULATOR, ControlLink.CABLE, null, null, R.string.controls_power_mains, "render_hub_9v_train_4548", 1991),
    LegoControl("RC Race Buggy Receiver Unit (8475)", "bb1381c01", "RC", ControlKind.RECEIVER, ControlLink.RADIO, null, "6 × AA", null, "render_hub_rc_buggy", 2002),
    LegoControl("12V Train Speed Regulator (7864)", "7864c01", "12V", ControlKind.REGULATOR, ControlLink.CABLE, null, null, R.string.controls_power_mains, "render_hub_12v_train", 1980),
    LegoControl("LEGO Education Controller", "45652", "LEGO Education", ControlKind.REMOTE, ControlLink.BLUETOOTH, null, "USB-C", null, "render_hub_edu_controller", 2025)
)
