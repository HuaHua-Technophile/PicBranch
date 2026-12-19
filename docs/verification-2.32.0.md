# PicBranch 2.32.0 photo editor verification

Baseline b81cb07 (2.31.0). Dedicated worktree. Device Redmi K80 Pro, Android 17, user 0. The system gallery was 5.4.3.12-1116-cn and the editor was 2.10.43.3.4. Reference input was docs/media/cover.jpg. The reference crop panel was opened on a private virtual display through the external image editor. Other tool names were checked against installed resources. This is not a complete interaction or pixel comparison.

## Results

- Gradle Wrapper tasks :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug passed. 108 JVM tests planned, 105 executed and passed, 0 failures, 3 skipped. SmbIntegrationTest, SourceCopyTest and SourceMoveTest require separate SMB fixtures. Lint reported 0 errors and 142 warnings.
- Final isolated device test selection, 12 planned, 12 executed and passed, 0 failures, 0 skipped. EditorDeviceTest (3), ToneRenderTest (3), FrameRenderDeviceTest (2), MarkupRenderTest (4). The two exported MediaStore test copies were reopened, checked, then removed by their returned URIs.
- Seven additional viewer-to-editor scenarios passed in zh-Hans, en, ja, es, pt, fr and ru. Each used the light app theme, a public Sundarbans sample from the demo album, and the dark editor canvas. 14 full display images at 1440 × 3200, 600 dpi, font scale 1.0. The test source and index were injected into the isolated package. The menu selection launched the real editor. Capture preceded the export dimension estimate correction.
- Scrcpy display sessions with lost primary focus were terminated. The original primary window returned after cleanup. No primary input was sent. Rendering tests and UI tests ran separately on verified virtual displays. The isolated client and test runner were removed after verifying both APK hashes.

## Cross-review

| ID | Area | Finding | Countercheck | Decision | Fixed | Evidence |
|---|---|---|---|---|---|---|
| #7 #19 | Tool changes | P1, a stale render could replace the active tool | Immutable steps alone do not order callbacks | Use request generations and clear pending navigation on failure | Yes | EditorActivity.render, EditorDeviceTest.editCancelUndoAndReopenPanels |
| #12 #52 | Frame ratio | P1, caption could alter target ratio | Original aspect and fixed aspect require different treatment | Include caption in fixed canvas calculation | Yes | FrameGeometryTest, FrameRenderDeviceTest |
| #19 #38 | Source access | P1, old selection after partial grants change | Album grant alone cannot prove access to an item | Reopen media and local items after backgrounding and before export | Implemented, revocation not device-tested | EditorActivity.verifyAccess and restoreAccess |
| #28 #39 | Import and memory | P2, large LUT lines and unnecessary output buffers | Input cap did not bound one line | Limit line bytes and count encoded bytes without a second buffer | Partial, peak memory not measured | ToneTools.Cube.read, EditorActivity.Counter |
| #49 #51 | Save | P0 risk if writing source in place | Backup and restoration differ across providers | Write a separate item only | Copy tested, no overwrites | EditorSource.publish, EditorDeviceTest.exportedCopiesReopenAndMatchTheSelectedFormat |
| #52 | Rotation | P1, immutable results could break later steps | A transformed bitmap may not allow writes | Normalize writable ARGB results | Yes | EditorDeviceTest.snapshotCropAndMutableReplay |
| #50 #55 | Device and languages | P2, system focus and locale drift | Build results do not establish visible labels | Verify isolated display, language and both images per locale | 14 shots checked | docs/media/l10n/*/editor.webp and reader-settings.webp |

Remaining gaps include OEM filter calibration, proprietary packs, reversible overwrite, persistence of edit points, special document/burst workflows, animation and HDR export, theme/process recreation, external picker, keyboard, accessibility, remote disconnects, old Android versions and memory stress. The mark and color render tests check representative pixels and invariants, not vendor equivalence.
