package com.draxilmotion.liftarm.data

import com.draxilmotion.liftarm.R
import com.draxilmotion.liftarm.ui.tools.PartRenders

data class LegoGear(val name: String, val teeth: Int, val imageRes: Int)

data class LegoMotor(val name: String, val rpm: Int?, val torque: Double?, val imageRes: Int?, val year: Int)

val standardGears = listOfNotNull(
    LegoGear("1 tooth (Worm)", 1, R.drawable.render_gear_1),
    LegoGear("4 tooth", 4, R.drawable.render_gear_4),
    LegoGear("8 tooth", 8, R.drawable.render_gear_8_a),
    LegoGear("8 tooth (Variant)", 8, R.drawable.render_gear_8_b),
    LegoGear("9 tooth", 9, R.drawable.render_gear_9),
    LegoGear("12 tooth", 12, R.drawable.render_gear_12),
    LegoGear("14 tooth", 14, R.drawable.render_gear_14_a),
    LegoGear("14 tooth (Variant)", 14, R.drawable.render_gear_14_b),
    LegoGear("14 tooth (Variant 2)", 14, R.drawable.render_gear_14_c),
    LegoGear("16 tooth", 16, R.drawable.render_gear_16),
    LegoGear("18 tooth", 18, R.drawable.render_gear_18),
    LegoGear("20 tooth", 20, R.drawable.render_gear_20),
    LegoGear("22 tooth", 22, R.drawable.render_gear_22),
    LegoGear("24 tooth", 24, R.drawable.render_gear_24),
    LegoGear("28 tooth", 28, R.drawable.render_gear_28_a),
    LegoGear("28 tooth (Variant 1)", 28, R.drawable.render_gear_28_b),
    LegoGear("28 tooth (Variant 2)", 28, R.drawable.render_gear_28_),
    LegoGear("36 tooth", 36, R.drawable.render_gear_36),
    LegoGear("40 tooth", 40, R.drawable.render_gear_40),
    LegoGear("60 tooth", 60, R.drawable.render_gear_60),
    LegoGear("60 tooth (Variant)", 60, R.drawable.render_gear_60_b),
    LegoGear("64 tooth", 64, R.drawable.render_gear_64),
    LegoGear("140 tooth", 140, R.drawable.render_gear_140)
)

val standardMotors = listOf(
    LegoMotor("Control+ Large Motor", 315, 8.81, R.drawable.render_motor_c_l, 2019),
    LegoMotor("Control+ XL Motor", 330, 8.81, R.drawable.render_motor_c_xl, 2019),
    LegoMotor("SPIKE Small Angular", 250, 1.2, R.drawable.render_motor_spike_s, 2021),
    LegoMotor("SPIKE Medium Angular", 228, 4.48, R.drawable.render_motor_spike_m, 2019),
    LegoMotor("SPIKE Large Angular", 213, 8.47, R.drawable.render_motor_spike_l, 2019),
    LegoMotor("Technic Large Angular Motor, grey (88017)", 213, 8.47, PartRenders.named["render_motor_technic_l_grey"] ?: R.drawable.render_motor_spike_l, 2020),
    LegoMotor("Technic Medium Angular Motor, grey (88018)", 228, 4.48, PartRenders.named["render_motor_technic_m_grey"] ?: R.drawable.render_motor_spike_m, 2020),
    LegoMotor("LEGO Education Single Motor (45650)", null, null, PartRenders.named["render_motor_edu_single"], 2025),
    LegoMotor("LEGO Education Double Motor (45651)", null, null, PartRenders.named["render_motor_edu_double"], 2025),
    LegoMotor("WeDo 2.0 Medium Motor", 380, 4.08, R.drawable.render_motor_wedo, 2016),
    LegoMotor("Boost Interactive Motor", 255, 4.08, R.drawable.render_motor_boost, 2017),
    LegoMotor("Power Functions M Motor", 405, 3.63, R.drawable.render_motor_pf_m, 2007),
    LegoMotor("Power Functions L Motor", 390, 6.48, R.drawable.render_motor_pf_l, 2012),
    LegoMotor("Power Functions XL Motor", 220, 14.5, R.drawable.render_motor_pf_xl, 2007),
    LegoMotor("Power Functions Servo Motor (99498)", 60, 25.0, R.drawable.render_motor_pf_servo, 2012),
    LegoMotor("Power Functions E-Motor (87577)", 780, 1.32, R.drawable.render_motor_pf_e, 2010),
    LegoMotor("EV3 Large Motor", 175, 17.3, R.drawable.render_motor_ev3_l, 2013),
    LegoMotor("EV3 Medium Motor", 260, 6.64, R.drawable.render_motor_ev3_m, 2013),
    LegoMotor("Mindstorms NXT Motor", 170, 16.7, R.drawable.render_motor_nxt, 2006),
    LegoMotor("9V RC Buggy Motor (5292)", 1700, 5.7, R.drawable.render_motor_9v_buggy, 2002),
    LegoMotor("9V Technic Motor (2838)", 4100, 0.45, R.drawable.render_motor_9v_2838, 1990),
    LegoMotor("9V Micro Motor (2986)", 35, 1.28, R.drawable.render_motor_9v_micro, 1993),
    LegoMotor("9V Mini-Motor (71427)", 360, 2.25, R.drawable.render_motor_9v_71427, 1997),
    LegoMotor("9V Mini-Motor (43362)", 340, 2.25, R.drawable.render_motor_9v_43362, 1998),
    LegoMotor("9V Geared Motor (47154)", 460, 2.25, R.drawable.render_motor_9v_47154, 2003),
    LegoMotor("9V Train Motor (590)", 2000, 0.9, R.drawable.render_motor_9v_train, 1991),
    LegoMotor("Power Functions Train Motor (8866)", 1900, 0.85, R.drawable.render_motor_pf_train, 2009),
    LegoMotor("Powered Up Train Motor (88011)", 1760, 0.88, R.drawable.render_motor_pu_train, 2018),
    LegoMotor("4.5V Motor with Switch (3142c01)", null, null, R.drawable.render_motor_4_5v_box_1970, 2000),
    LegoMotor("4.5V Technic Motor (6216m2)", null, null, R.drawable.render_motor_4_5v_technic, 1982),
    LegoMotor("4.5V Train Motor (x469b)", null, null, R.drawable.render_motor_4_5v_train, 1976),
    LegoMotor("12V Train Motor (x550b)", null, null, R.drawable.render_motor_12v_train, 1974)
)

val measuredMotors = standardMotors.filter { it.rpm != null && it.torque != null }
