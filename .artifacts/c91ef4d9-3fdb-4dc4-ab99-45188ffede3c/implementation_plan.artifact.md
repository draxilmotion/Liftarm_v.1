# Implementation Plan - PF Servo Emulation

Implement Power Functions (PF) Servo emulation logic to support legacy PF Servo motors that require discrete 7-step inputs.

## Proposed Changes

### [MocInternalViewModel.kt](file:///C:/Users/ivans/AndroidStudioProjects/MyApplication2/app/src/main/java/com/example/myapplication/ui/MocInternalViewModel.kt)

#### [MODIFY] `PortConfig` Data Class
- Add `isPfServo: Boolean = false` to the `PortConfig` data class.

#### [NEW] PF Servo Math Helper
- Add `applyPfServoMath(rawSpeed: Float): Float` to discretize smooth input into 7 discrete steps (approx 14.28% increments).

#### [MODIFY] Motor Dispatch Logic (`processWidgetInput`)
- Update motor speed calculation to check `portConfig.isPfServo`.
- Apply `applyPfServoMath` if enabled for the port before sending the command.

#### [NEW] ViewModel Helper
- Add `togglePortPfServo(railIndex: Int, portId: String)` to toggle the PF Servo mode for a specific port in a logic rail.

---

### [MocInternalScreen.kt](file:///C:/Users/ivans/AndroidStudioProjects/MyApplication2/app/src/main/java/com/example/myapplication/ui/MocInternalScreen.kt)

#### [NEW] `PortSettingsDialog` Composable
- Create a new dialog that allows users to configure individual port settings.
- Include a toggle for **Reverse Port**.
- Include a toggle for **PF Servo Mode** with a helpful hint: *"Forces 7-step discrete output for legacy PF Servo motors."*

#### [MODIFY] `LogicRailRow`
- Update the port slot interaction.
- Add `onLongPress` to open the new `PortSettingsDialog`.
- Keep the single tap for quick **Reverse** toggling for better UX.

## Verification Plan

### Automated Tests
- I will verify the code builds successfully.
- I will verify that `applyPfServoMath` correctly discretizes values (e.g., 50f -> ~42.85f or ~57.14f depending on rounding).

### Manual Verification
1.  Open the **Logic** tab.
2.  Long-press a connected port block (e.g., Port A).
3.  Verify the **Port Settings Dialog** opens with both "Reverse" and "PF Servo Mode" options.
4.  Enable **PF Servo Mode**.
5.  Assign a Slider or Joystick to this port.
6.  Move the slider/joystick slowly and verify (via logs or physical motor) that it moves in discrete steps instead of smooth rotation.
7.  Verify that the setting is persisted when switching tabs.
