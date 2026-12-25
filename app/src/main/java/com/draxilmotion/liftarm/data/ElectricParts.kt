package com.draxilmotion.liftarm.data

import com.draxilmotion.liftarm.R

enum class SensorKind(val label: Int) {
    COLOR(R.string.sensor_kind_color),
    LIGHT(R.string.sensor_kind_light),
    DISTANCE(R.string.sensor_kind_distance),
    FORCE(R.string.sensor_kind_force),
    TOUCH(R.string.sensor_kind_touch),
    TILT(R.string.sensor_kind_tilt),
    GYRO(R.string.sensor_kind_gyro),
    SOUND(R.string.sensor_kind_sound),
    ROTATION(R.string.sensor_kind_rotation),
    TEMPERATURE(R.string.sensor_kind_temperature),
    INFRARED(R.string.sensor_kind_infrared)
}

data class LegoSensor(
    val name: String,
    val partNum: String?,
    val family: String,
    val plug: String,
    val kinds: List<SensorKind>,
    val colors: Int?,
    val range: String?,
    val noteRes: Int?,
    val imageName: String,
    val year: Int
)

private const val PU = "Powered Up"
private const val NXT_EV3 = "NXT / EV3"

val standardSensors = listOf(
    LegoSensor("Color & Distance Sensor (88007)", "bb0891c01", "Powered Up", PU, listOf(SensorKind.COLOR, SensorKind.DISTANCE), 6, "≤ 10 cm", R.string.sensor_note_pf_ir, "render_sensor_pu_color_distance", 2017),
    LegoSensor("Color Sensor (45605)", "37308c01", "SPIKE", PU, listOf(SensorKind.COLOR, SensorKind.LIGHT), 8, null, null, "render_sensor_spike_color", 2019),
    LegoSensor("Distance Sensor (45604)", "37316c01", "SPIKE", PU, listOf(SensorKind.DISTANCE), null, "5–200 cm", R.string.sensor_note_eyes, "render_sensor_spike_distance", 2019),
    LegoSensor("Force Sensor (45606)", "37312c01", "SPIKE", PU, listOf(SensorKind.FORCE, SensorKind.TOUCH), null, "0–10 N", null, "render_sensor_spike_force", 2019),
    LegoSensor("LEGO Education Color Sensor (45653)", null, "LEGO Education", "Bluetooth", listOf(SensorKind.COLOR), 6, "4–16 mm", R.string.sensor_note_edu_wireless, "render_sensor_edu_color", 2025),
    LegoSensor("WeDo 2.0 Motion Sensor (45304)", "20844", "WeDo 2.0", PU, listOf(SensorKind.DISTANCE), null, "≤ 15 cm", null, "render_sensor_wedo2_motion", 2016),
    LegoSensor("WeDo 2.0 Tilt Sensor (45305)", "20841", "WeDo 2.0", PU, listOf(SensorKind.TILT), null, null, R.string.sensor_note_tilt_shake, "render_sensor_wedo2_tilt", 2016),
    LegoSensor("EV3 Touch Sensor (45507)", "95648", "EV3", NXT_EV3, listOf(SensorKind.TOUCH), null, null, null, "render_sensor_ev3_touch", 2013),
    LegoSensor("EV3 Color Sensor (45506)", "95650", "EV3", NXT_EV3, listOf(SensorKind.COLOR, SensorKind.LIGHT), 7, null, null, "render_sensor_ev3_color", 2013),
    LegoSensor("EV3 Ultrasonic Sensor (45504)", "95652", "EV3", NXT_EV3, listOf(SensorKind.DISTANCE), null, "3–250 cm", null, "render_sensor_ev3_ultrasonic", 2013),
    LegoSensor("EV3 Gyro Sensor (45505)", "99380", "EV3", NXT_EV3, listOf(SensorKind.GYRO), null, "≤ 440°/s", null, "render_sensor_ev3_gyro", 2013),
    LegoSensor("EV3 Infrared Sensor (45509)", "95654", "EV3", NXT_EV3, listOf(SensorKind.DISTANCE, SensorKind.INFRARED), null, "≤ 70 cm", R.string.sensor_note_ir_beacon, "render_sensor_ev3_infrared", 2013),
    LegoSensor("NXT Touch Sensor (9843)", "53793", "NXT", NXT_EV3, listOf(SensorKind.TOUCH), null, null, null, "render_sensor_nxt_touch", 2006),
    LegoSensor("NXT Light Sensor (9844)", "55969", "NXT", NXT_EV3, listOf(SensorKind.LIGHT), null, null, null, "render_sensor_nxt_light", 2006),
    LegoSensor("NXT Sound Sensor (9845)", "55963", "NXT", NXT_EV3, listOf(SensorKind.SOUND), null, "≤ 90 dB", null, "render_sensor_nxt_sound", 2006),
    LegoSensor("NXT Ultrasonic Sensor (9846)", "53792", "NXT", NXT_EV3, listOf(SensorKind.DISTANCE), null, "5–255 cm", null, "render_sensor_nxt_ultrasonic", 2006),
    LegoSensor("NXT Color Sensor (9694)", "64892", "NXT", NXT_EV3, listOf(SensorKind.COLOR, SensorKind.LIGHT), 6, null, R.string.sensor_note_color_lamp, "render_sensor_nxt_color", 2009),
    LegoSensor("RCX Touch Sensor", "879", "RCX", "9V", listOf(SensorKind.TOUCH), null, null, null, "render_sensor_rcx_touch", 1997),
    LegoSensor("RCX Light Sensor (9758)", "2982c01", "RCX", "9V", listOf(SensorKind.LIGHT), null, null, null, "render_sensor_rcx_light", 1996),
    LegoSensor("RCX Rotation Sensor (9756)", "2977c01", "RCX", "9V", listOf(SensorKind.ROTATION), null, null, R.string.sensor_note_rotation, "render_sensor_rcx_rotation", 1995),
    LegoSensor("RCX Temperature Sensor (9755)", "2980c01", "RCX", "9V", listOf(SensorKind.TEMPERATURE), null, "−20…+70 °C", null, "render_sensor_rcx_temperature", 1995),
    LegoSensor("WeDo Motion Sensor (9583)", null, "WeDo", "Power Functions", listOf(SensorKind.DISTANCE), null, "≤ 15 cm", null, "render_sensor_wedo1_motion", 2009),
    LegoSensor("WeDo Tilt Sensor (9584)", null, "WeDo", "Power Functions", listOf(SensorKind.TILT), null, null, R.string.sensor_note_tilt, "render_sensor_wedo1_tilt", 2009)
)

data class LegoLight(
    val name: String,
    val partNum: String?,
    val family: String,
    val plug: String,
    val sourceRes: Int,
    val count: Int,
    val noteRes: Int?,
    val imageName: String,
    val year: Int
)

val standardLights = listOf(
    LegoLight("Power Functions LED Lights (8870)", null, "Power Functions", "Power Functions", R.plurals.light_leds, 2, R.string.light_note_pf, "render_light_pf", 2008),
    LegoLight("Powered Up Light (88005)", null, "Powered Up", PU, R.plurals.light_leds, 2, R.string.light_note_dim, "render_light_pu", 2018),
    LegoLight("3×3 Color Light Matrix (45608)", "47592c01", "SPIKE", PU, R.plurals.light_rgb_leds, 9, R.string.light_note_matrix, "render_light_spike_matrix", 2021),
    LegoLight("4.5V Light Brick 2 × 4", "x456", "4.5V", "4.5V", R.plurals.light_bulbs, 1, null, "render_light_4_5v_brick", 1957),
    LegoLight("12V Light Brick 2 × 2", "08010ac01", "12V", "12V", R.plurals.light_bulbs, 1, null, "render_light_12v_brick", 1980)
)

data class LegoCable(
    val name: String,
    val partNum: String?,
    val family: String,
    val plug: String,
    val length: String?,
    val noteRes: Int?,
    val imageName: String,
    val year: Int?,
    val size: String? = null
)

val standardCables = listOf(
    LegoCable("EV3 Cable 25 cm (45514)", "bb0601", "EV3", NXT_EV3, "25 cm", R.string.cable_note_nxt_ev3, "render_cable_ev3_25", 2013),
    LegoCable("NXT Cable 20 cm (8529)", "55804", "NXT", NXT_EV3, "20 cm", R.string.cable_note_nxt_ev3, "render_cable_nxt_20", 2006),
    LegoCable("NXT Cable 35 cm (8529)", "55805", "NXT", NXT_EV3, "35 cm", R.string.cable_note_nxt_ev3, "render_cable_nxt_35", 2006),
    LegoCable("NXT Cable 50 cm (8529)", "55806", "NXT", NXT_EV3, "50 cm", R.string.cable_note_nxt_ev3, "render_cable_nxt_50", 2006),
    LegoCable("NXT Cable 72 cm", "55807", "NXT", NXT_EV3, "72 cm", R.string.cable_note_nxt_ev3, "render_cable_nxt_72", null),
    LegoCable("NXT Cable 93 cm", "55808", "NXT", NXT_EV3, "93 cm", R.string.cable_note_nxt_ev3, "render_cable_nxt_93", null),
    LegoCable("NXT Converter Cable (8528)", null, "NXT", "NXT / EV3 · 9V", "39 cm", R.string.cable_note_converter, "render_cable_nxt_converter", 2006),
    LegoCable("Power Functions Extension Wire 20 cm (8886)", null, "Power Functions", "Power Functions", "20 cm", R.string.cable_note_pf_9v, "render_cable_pf_20", 2008),
    LegoCable("Power Functions Extension Wire 50 cm (8871)", null, "Power Functions", "Power Functions", "50 cm", R.string.cable_note_pf_9v, "render_cable_pf_50", 2009),
    LegoCable("9V Wire 11L", "5306bc011", "9V", "9V", "9 cm", R.string.cable_note_9v_stack, "render_cable_9v_11", null),
    LegoCable("9V Wire 15L", "5306bc015", "9V", "9V", "12 cm", R.string.cable_note_9v_stack, "render_cable_9v_15", null),
    LegoCable("9V Wire 17L", "5306bc017", "9V", "9V", "14 cm", R.string.cable_note_9v_stack, "render_cable_9v_17", null),
    LegoCable("9V Wire 20L", "5306bc020", "9V", "9V", "16 cm", R.string.cable_note_9v_stack, "render_cable_9v_20", null),
    LegoCable("9V Wire 21L", "5306bc021", "9V", "9V", "17 cm", R.string.cable_note_9v_stack, "render_cable_9v_21", null),
    LegoCable("9V Wire 26L", "5306bc026", "9V", "9V", "21 cm", R.string.cable_note_9v_stack, "render_cable_9v_26", null),
    LegoCable("9V Wire 33L", "5306bc033", "9V", "9V", "26 cm", R.string.cable_note_9v_stack, "render_cable_9v_33", null),
    LegoCable("9V Wire 36L", "5306bc036", "9V", "9V", "29 cm", R.string.cable_note_9v_stack, "render_cable_9v_36", null),
    LegoCable("9V Wire 46L", "5306bc046", "9V", "9V", "37 cm", R.string.cable_note_9v_stack, "render_cable_9v_46", null),
    LegoCable("9V Wire 69L", "5306bc069", "9V", "9V", "55 cm", R.string.cable_note_9v_stack, "render_cable_9v_69", null),
    LegoCable("9V Wire 164L", "5306bc164", "9V", "9V", "131 cm", R.string.cable_note_9v_stack, "render_cable_9v_164", null),
    LegoCable("9V Wire 168L", "5306bc168", "9V", "9V", "134 cm", R.string.cable_note_9v_stack, "render_cable_9v_168", null),
    LegoCable("9V Wire 378L", "5306bc378", "9V", "9V", "302 cm", R.string.cable_note_9v_stack, "render_cable_9v_378", null),
    LegoCable("Electric Plate 2 × 8 with Contacts", "4758", "9V", "9V", null, R.string.cable_note_electric_plate, "render_cable_plate_2x8", 1986, "2 × 8"),
    LegoCable("Electric Plate 2 × 4 with Contacts", "4757", "9V", "9V", null, R.string.cable_note_electric_plate, "render_cable_plate_2x4", 1986, "2 × 4")
)
