# Task: Fix Navigation Crash

- [ ] **Consolidate Navigation Architecture**
    - [ ] Remove conditional root logic in `SetSearchScreen.kt`
    - [ ] Restore `ModalNavigationDrawer` as the single root
    - [ ] Update `gesturesEnabled` for Splash safety
    - [ ] Wrap `TopAppBar` in conditional check
    - [ ] Consolidate all routes into one `NavHost`
- [ ] **Verification**
    - [ ] Build project
    - [ ] Verify startup flow manually
